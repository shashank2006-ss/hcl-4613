package com.ecommerce.authservice.service;

import com.ecommerce.authservice.entity.EmailOtp;
import com.ecommerce.authservice.entity.OtpPurpose;
import com.ecommerce.authservice.entity.PhoneOtpChallenge;
import com.ecommerce.authservice.entity.User;
import com.ecommerce.authservice.exception.ApiException;
import com.ecommerce.authservice.repository.EmailOtpRepository;
import com.ecommerce.authservice.repository.PhoneOtpChallengeRepository;
import com.ecommerce.authservice.security.CryptoUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Service
public class OtpService {

    private static final int MAX_ATTEMPTS = 5;

    private final EmailOtpRepository otpRepository;
    private final PhoneOtpChallengeRepository phoneOtpRepository;
    private final EmailService emailService;
    private final SmsService smsService;
    private final long otpTtlSeconds;

    public OtpService(
            EmailOtpRepository otpRepository,
            PhoneOtpChallengeRepository phoneOtpRepository,
            EmailService emailService,
            SmsService smsService,
            @Value("${app.auth.otp-expiration-seconds:300}") long otpTtlSeconds) {
        this.otpRepository = otpRepository;
        this.phoneOtpRepository = phoneOtpRepository;
        this.emailService = emailService;
        this.smsService = smsService;
        this.otpTtlSeconds = otpTtlSeconds;
    }

    @Transactional
    public IssuedChallenge issueChallenge(User user, OtpPurpose purpose) {
        otpRepository.invalidateActiveOtps(user.getId(), purpose, Instant.now());

        String rawOtp = CryptoUtils.generateNumericOtp(6);
        String rawChallenge = CryptoUtils.generateOpaqueToken();

        EmailOtp entity = buildOtpEntity(user, purpose, rawOtp, CryptoUtils.sha256Hex(rawChallenge));
        otpRepository.save(entity);
        emailService.sendOtpEmail(user.getEmail(), rawOtp, purpose, Math.max(1, otpTtlSeconds / 60));

        return new IssuedChallenge(rawChallenge, purpose, user.getEmail(), null);
    }

    @Transactional
    public IssuedChallenge resendChallenge(String rawChallengeToken) {
        EmailOtp existing = otpRepository
                .findByChallengeTokenHash(CryptoUtils.sha256Hex(rawChallengeToken))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid OTP session"));

        if (existing.isConsumed()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "OTP session already completed; please restart");
        }
        return issueChallenge(existing.getUser(), existing.getPurpose());
    }

    @Transactional
    public VerifiedChallenge verifyChallenge(String rawChallengeToken, String rawOtp) {
        EmailOtp otpEntity = otpRepository
                .findByChallengeTokenHash(CryptoUtils.sha256Hex(rawChallengeToken))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid or expired OTP session"));

        validateAndConsumeOtp(otpEntity, rawOtp);
        return new VerifiedChallenge(otpEntity.getUser(), otpEntity.getPurpose());
    }

    @Transactional
    public IssuedPhoneChallenge issuePhoneChallenge(String normalizedPhone) {
        phoneOtpRepository.invalidateActiveChallenges(normalizedPhone, Instant.now());

        String rawChallenge = CryptoUtils.generateOpaqueToken();
        PhoneOtpChallenge entity = new PhoneOtpChallenge();
        entity.setPhoneNumber(normalizedPhone);
        entity.setChallengeTokenHash(CryptoUtils.sha256Hex(rawChallenge));
        entity.setExpiresAt(Instant.now().plus(otpTtlSeconds, ChronoUnit.SECONDS));

        if (smsService.isVerifyConfigured()) {
            entity.setOtpHash("TWILIO_VERIFY");
            phoneOtpRepository.save(entity);
            smsService.sendVerifyOtp(normalizedPhone);
        } else {
            String rawOtp = CryptoUtils.generateNumericOtp(6);
            entity.setOtpHash(CryptoUtils.sha256Hex(rawOtp));
            phoneOtpRepository.save(entity);
            smsService.sendOtpSms(normalizedPhone, rawOtp, Math.max(1, otpTtlSeconds / 60));
        }

        return new IssuedPhoneChallenge(rawChallenge, normalizedPhone, null);
    }

    @Transactional
    public IssuedPhoneChallenge resendPhoneChallenge(String rawChallengeToken) {
        PhoneOtpChallenge existing = phoneOtpRepository
                .findByChallengeTokenHash(CryptoUtils.sha256Hex(rawChallengeToken))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid phone OTP session"));

        if (existing.isConsumed()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Phone OTP session already completed; please restart");
        }
        return issuePhoneChallenge(existing.getPhoneNumber());
    }

    @Transactional
    public String verifyPhoneChallenge(String rawChallengeToken, String rawOtp) {
        PhoneOtpChallenge challenge = phoneOtpRepository
                .findByChallengeTokenHash(CryptoUtils.sha256Hex(rawChallengeToken))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid or expired phone OTP session"));

        if ("TWILIO_VERIFY".equals(challenge.getOtpHash())) {
            if (challenge.isConsumed()) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "OTP has already been used");
            }
            if (challenge.isExpired()) {
                throw new ApiException(HttpStatus.UNAUTHORIZED, "OTP has expired; please request a new code");
            }
            if (challenge.getAttempts() >= MAX_ATTEMPTS) {
                throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "Too many wrong OTP attempts; request a new code");
            }
            if (!smsService.checkVerifyOtp(challenge.getPhoneNumber(), rawOtp.trim())) {
                challenge.setAttempts(challenge.getAttempts() + 1);
                phoneOtpRepository.save(challenge);
                throw new ApiException(HttpStatus.UNAUTHORIZED, "Incorrect OTP code");
            }
            challenge.setConsumedAt(Instant.now());
            phoneOtpRepository.save(challenge);
            return challenge.getPhoneNumber();
        }

        verifyOtpCodeOrThrow(
                challenge.isConsumed(),
                challenge.isExpired(),
                challenge.getAttempts(),
                challenge.getOtpHash(),
                rawOtp,
                () -> {
                    challenge.setAttempts(challenge.getAttempts() + 1);
                    phoneOtpRepository.save(challenge);
                },
                () -> {
                    challenge.setConsumedAt(Instant.now());
                    phoneOtpRepository.save(challenge);
                }
        );
        return challenge.getPhoneNumber();
    }

    @Transactional
    public String issuePasswordResetOtp(User user) {
        otpRepository.invalidateActiveOtps(user.getId(), OtpPurpose.PASSWORD_RESET, Instant.now());

        String rawOtp = CryptoUtils.generateNumericOtp(6);
        EmailOtp entity = buildOtpEntity(user, OtpPurpose.PASSWORD_RESET, rawOtp, null);
        otpRepository.save(entity);
        emailService.sendOtpEmail(user.getEmail(), rawOtp, OtpPurpose.PASSWORD_RESET, Math.max(1, otpTtlSeconds / 60));
        return null;
    }

    @Transactional
    public void verifyAndConsumePasswordResetOtp(User user, String rawOtp) {
        EmailOtp otpEntity = otpRepository
                .findTopByUserIdAndPurposeAndConsumedAtIsNullOrderByCreatedAtDesc(user.getId(), OtpPurpose.PASSWORD_RESET)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "No active password reset OTP found"));

        validateAndConsumeOtp(otpEntity, rawOtp);
    }

    public long getOtpTtlSeconds() {
        return otpTtlSeconds;
    }

    private EmailOtp buildOtpEntity(User user, OtpPurpose purpose, String rawOtp, String challengeHash) {
        EmailOtp entity = new EmailOtp();
        entity.setUser(user);
        entity.setPurpose(purpose);
        entity.setOtpHash(CryptoUtils.sha256Hex(rawOtp));
        entity.setChallengeTokenHash(challengeHash);
        entity.setExpiresAt(Instant.now().plus(otpTtlSeconds, ChronoUnit.SECONDS));
        return entity;
    }

    private void validateAndConsumeOtp(EmailOtp otpEntity, String rawOtp) {
        verifyOtpCodeOrThrow(
                otpEntity.isConsumed(),
                otpEntity.isExpired(),
                otpEntity.getAttempts(),
                otpEntity.getOtpHash(),
                rawOtp,
                () -> {
                    otpEntity.setAttempts(otpEntity.getAttempts() + 1);
                    otpRepository.save(otpEntity);
                },
                () -> {
                    otpEntity.setConsumedAt(Instant.now());
                    otpRepository.save(otpEntity);
                }
        );
    }

    private void verifyOtpCodeOrThrow(
            boolean consumed,
            boolean expired,
            int attempts,
            String expectedHash,
            String rawOtp,
            Runnable onWrongAttempt,
            Runnable onSuccess) {
        if (consumed) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "OTP has already been used");
        }
        if (expired) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "OTP has expired; please request a new code");
        }
        if (attempts >= MAX_ATTEMPTS) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "Too many wrong OTP attempts; request a new code");
        }

        String candidateHash = CryptoUtils.sha256Hex(rawOtp.trim());
        if (!candidateHash.equals(expectedHash)) {
            onWrongAttempt.run();
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Incorrect OTP code");
        }

        onSuccess.run();
    }

    public record IssuedChallenge(String challengeToken, OtpPurpose purpose, String email, String devOtpPreview) {
    }

    public record VerifiedChallenge(User user, OtpPurpose purpose) {
    }

    public record IssuedPhoneChallenge(String challengeToken, String phoneNumber, String devOtpPreview) {
    }
}
