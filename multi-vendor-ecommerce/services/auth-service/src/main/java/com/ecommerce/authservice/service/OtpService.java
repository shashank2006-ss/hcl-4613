package com.ecommerce.authservice.service;

import com.ecommerce.authservice.entity.EmailOtp;
import com.ecommerce.authservice.entity.OtpPurpose;
import com.ecommerce.authservice.entity.User;
import com.ecommerce.authservice.exception.ApiException;
import com.ecommerce.authservice.repository.EmailOtpRepository;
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
    private final EmailService emailService;
    private final long otpTtlSeconds;

    public OtpService(
            EmailOtpRepository otpRepository,
            EmailService emailService,
            @Value("${app.auth.otp-expiration-seconds:300}") long otpTtlSeconds) {
        this.otpRepository = otpRepository;
        this.emailService = emailService;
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

        String devPreview = emailService.isSmtpConfigured() ? null : rawOtp;
        return new IssuedChallenge(rawChallenge, purpose, user.getEmail(), devPreview);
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
    public String issuePasswordResetOtp(User user) {
        otpRepository.invalidateActiveOtps(user.getId(), OtpPurpose.PASSWORD_RESET, Instant.now());

        String rawOtp = CryptoUtils.generateNumericOtp(6);
        EmailOtp entity = buildOtpEntity(user, OtpPurpose.PASSWORD_RESET, rawOtp, null);
        otpRepository.save(entity);
        emailService.sendOtpEmail(user.getEmail(), rawOtp, OtpPurpose.PASSWORD_RESET, Math.max(1, otpTtlSeconds / 60));
        return emailService.isSmtpConfigured() ? null : rawOtp;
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
        if (otpEntity.isConsumed()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "OTP has already been used");
        }
        if (otpEntity.isExpired()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "OTP has expired; please request a new code");
        }
        if (otpEntity.getAttempts() >= MAX_ATTEMPTS) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "Too many wrong OTP attempts; request a new code");
        }

        String candidateHash = CryptoUtils.sha256Hex(rawOtp.trim());
        if (!candidateHash.equals(otpEntity.getOtpHash())) {
            otpEntity.setAttempts(otpEntity.getAttempts() + 1);
            otpRepository.save(otpEntity);
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Incorrect OTP code");
        }

        otpEntity.setConsumedAt(Instant.now());
        otpRepository.save(otpEntity);
    }

    public record IssuedChallenge(String challengeToken, OtpPurpose purpose, String email, String devOtpPreview) {
    }

    public record VerifiedChallenge(User user, OtpPurpose purpose) {
    }
}
