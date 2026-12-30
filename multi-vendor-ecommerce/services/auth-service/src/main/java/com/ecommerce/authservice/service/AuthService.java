package com.ecommerce.authservice.service;

import com.ecommerce.authservice.dto.request.*;
import com.ecommerce.authservice.dto.response.AuthResponse;
import com.ecommerce.authservice.dto.response.LoginResponse;
import com.ecommerce.authservice.dto.response.UserContactResponse;
import com.ecommerce.authservice.dto.response.UserSummaryResponse;
import com.ecommerce.authservice.entity.*;
import com.ecommerce.authservice.exception.ApiException;
import com.ecommerce.authservice.repository.RefreshTokenRepository;
import com.ecommerce.authservice.repository.RoleRepository;
import com.ecommerce.authservice.repository.UserRepository;
import com.ecommerce.authservice.security.CryptoUtils;
import com.ecommerce.authservice.security.PhoneNumberUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final TokenService tokenService;
    private final OtpService otpService;
    private final boolean otpEnabled;

    public AuthService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            TokenService tokenService,
            OtpService otpService,
            @Value("${app.auth.otp-enabled:true}") boolean otpEnabled) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.tokenService = tokenService;
        this.otpService = otpService;
        this.otpEnabled = otpEnabled;
    }

    @Transactional
    public LoginResponse register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase();
        String normalizedPhone = (request.phoneNumber() != null && !request.phoneNumber().isBlank())
                ? PhoneNumberUtils.normalize(request.phoneNumber())
                : null;

        User existing = userRepository.findByEmail(email).orElse(null);
        if (existing != null && existing.isEmailVerified()) {
            throw new ApiException(HttpStatus.CONFLICT, "Email is already registered. Please sign in.");
        }
        if (normalizedPhone != null) {
            userRepository.findByPhoneNumber(normalizedPhone)
                    .filter(other -> existing == null || !other.getId().equals(existing.getId()))
                    .ifPresent(other -> {
                        throw new ApiException(HttpStatus.CONFLICT, "Phone number is already linked to another account.");
                    });
        }

        User user = (existing != null) ? existing : new User();
        if (existing == null) {
            Role customerRole = roleRepository.findByName(RoleName.ROLE_CUSTOMER)
                    .orElseThrow(() -> new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Default role missing"));
            user.setEmail(email);
            user.setAuthProvider(AuthProvider.LOCAL);
            user.setStatus(UserStatus.ACTIVE);
            user.addRole(customerRole);
        }
        if (normalizedPhone != null) {
            user.setPhoneNumber(normalizedPhone);
        }
        user.setPasswordHash(passwordEncoder.encode(request.password()));

        if (!otpEnabled) {
            user.setEmailVerified(true);
            User saved = userRepository.save(user);
            return LoginResponse.authenticated(tokenService.issueTokens(saved));
        }

        user.setEmailVerified(false);
        User saved = userRepository.save(user);
        return toChallengeResponse(otpService.issueChallenge(saved, OtpPurpose.REGISTER));
    }

    @Transactional
    public LoginResponse login(LoginRequest request) {
        String email = request.email().trim().toLowerCase();

        User existing = userRepository.findByEmail(email).orElse(null);
        if (existing != null && existing.getPasswordHash() == null) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "This account uses " + existing.getAuthProvider() + " sign-in. Continue with "
                            + existing.getAuthProvider() + " or set a password via Forgot Password."
            );
        }

        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(email, request.password())
        );

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));

        if (otpEnabled && !user.isEmailVerified()) {
            return toChallengeResponse(otpService.issueChallenge(user, OtpPurpose.REGISTER));
        }

        return LoginResponse.authenticated(tokenService.issueTokens(user));
    }

    @Transactional
    public LoginResponse sendPhoneLoginOtp(PhoneOtpSendRequest request) {
        String normalizedPhone = PhoneNumberUtils.normalize(request.phoneNumber());
        userRepository.findByPhoneNumber(normalizedPhone).ifPresent(existing -> {
            if (existing.getStatus() != UserStatus.ACTIVE) {
                throw new ApiException(HttpStatus.FORBIDDEN, "User account is suspended");
            }
        });

        OtpService.IssuedPhoneChallenge issued = otpService.issuePhoneChallenge(normalizedPhone);
        return LoginResponse.phoneOtpChallenge(
                issued.challengeToken(),
                issued.phoneNumber(),
                otpService.getOtpTtlSeconds(),
                issued.devOtpPreview()
        );
    }

    @Transactional
    public AuthResponse verifyPhoneLoginOtp(PhoneOtpVerifyRequest request) {
        String verifiedPhone = otpService.verifyPhoneChallenge(request.challengeToken(), request.otp());

        User user = userRepository.findByPhoneNumber(verifiedPhone)
                .map(existing -> {
                    if (existing.getStatus() != UserStatus.ACTIVE) {
                        throw new ApiException(HttpStatus.FORBIDDEN, "User account is suspended");
                    }
                    if (!existing.isPhoneVerified()) {
                        existing.setPhoneVerified(true);
                        return userRepository.save(existing);
                    }
                    return existing;
                })
                .orElseGet(() -> createPhoneUser(verifiedPhone));

        return tokenService.issueTokens(user);
    }

    @Transactional
    public LoginResponse resendPhoneLoginOtp(ResendOtpRequest request) {
        OtpService.IssuedPhoneChallenge issued = otpService.resendPhoneChallenge(request.challengeToken());
        return LoginResponse.phoneOtpChallenge(
                issued.challengeToken(),
                issued.phoneNumber(),
                otpService.getOtpTtlSeconds(),
                issued.devOtpPreview()
        );
    }

    @Transactional
    public LoginResponse requestPasswordlessLoginOtp(ForgotPasswordRequest request) {
        String email = request.email().trim().toLowerCase();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "No account found for this email. Please sign up first."));

        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new ApiException(HttpStatus.FORBIDDEN, "User account is suspended");
        }

        return toChallengeResponse(otpService.issueChallenge(user, OtpPurpose.LOGIN));
    }

    @Transactional
    public AuthResponse verifyOtp(VerifyOtpRequest request) {
        OtpService.VerifiedChallenge verified = otpService.verifyChallenge(request.challengeToken(), request.otp());
        User user = verified.user();

        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new ApiException(HttpStatus.FORBIDDEN, "User account is suspended");
        }

        if (!user.isEmailVerified()) {
            user.setEmailVerified(true);
            userRepository.save(user);
        }

        return tokenService.issueTokens(user);
    }

    @Transactional
    public LoginResponse resendOtp(ResendOtpRequest request) {
        return toChallengeResponse(otpService.resendChallenge(request.challengeToken()));
    }

    @Transactional
    public String forgotPassword(ForgotPasswordRequest request) {
        String email = request.email().trim().toLowerCase();
        return userRepository.findByEmail(email)
                .filter(u -> u.getStatus() == UserStatus.ACTIVE)
                .map(otpService::issuePasswordResetOtp)
                .orElse(null);
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        String email = request.email().trim().toLowerCase();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Invalid email or OTP"));

        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new ApiException(HttpStatus.FORBIDDEN, "User account is suspended");
        }

        otpService.verifyAndConsumePasswordResetOtp(user, request.otp());
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        user.setEmailVerified(true);
        userRepository.save(user);
        refreshTokenRepository.revokeAllActiveTokensByUserId(user.getId(), Instant.now());
    }

    @Transactional
    public AuthResponse refresh(RefreshTokenRequest request) {
        String tokenHash = CryptoUtils.sha256Hex(request.refreshToken());

        RefreshToken existing = refreshTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid refresh token"));

        if (!existing.isActive()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Refresh token is expired or revoked");
        }

        User user = existing.getUser();
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new ApiException(HttpStatus.FORBIDDEN, "User account is suspended");
        }

        existing.setRevokedAt(Instant.now());
        refreshTokenRepository.save(existing);

        return tokenService.issueTokens(user);
    }

    @Transactional
    public void logout(RefreshTokenRequest request) {
        String tokenHash = CryptoUtils.sha256Hex(request.refreshToken());
        refreshTokenRepository.findByTokenHash(tokenHash).ifPresent(token -> {
            if (!token.isRevoked()) {
                token.setRevokedAt(Instant.now());
                refreshTokenRepository.save(token);
            }
        });
    }

    @Transactional
    public UserSummaryResponse grantVendorRole(Long authUserId) {
        User user = userRepository.findById(authUserId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));

        Role vendorRole = roleRepository.findByName(RoleName.ROLE_VENDOR)
                .orElseThrow(() -> new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Vendor role missing"));

        user.addRole(vendorRole);
        User saved = userRepository.save(user);
        return UserSummaryResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public UserContactResponse getUserContact(Long authUserId) {
        User user = userRepository.findById(authUserId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
        return new UserContactResponse(user.getId(), user.getEmail(), user.getPhoneNumber());
    }

    @Transactional(readOnly = true)
    public Page<UserSummaryResponse> listUsers(UserStatus status, Pageable pageable) {
        Page<User> page = (status != null)
                ? userRepository.findByStatus(status, pageable)
                : userRepository.findAll(pageable);
        return page.map(UserSummaryResponse::from);
    }

    @Transactional
    public UserSummaryResponse updateUserStatus(Long userId, UserStatus newStatus) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));

        user.setStatus(newStatus);
        User saved = userRepository.save(user);

        if (newStatus == UserStatus.SUSPENDED) {
            refreshTokenRepository.revokeAllActiveTokensByUserId(userId, Instant.now());
        }
        return UserSummaryResponse.from(saved);
    }

    private User createPhoneUser(String phoneNumber) {
        Role customerRole = roleRepository.findByName(RoleName.ROLE_CUSTOMER)
                .orElseThrow(() -> new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Default role missing"));

        User created = new User();
        created.setPhoneNumber(phoneNumber);
        created.setPhoneVerified(true);
        created.setAuthProvider(AuthProvider.PHONE);
        created.setStatus(UserStatus.ACTIVE);
        created.addRole(customerRole);
        return userRepository.save(created);
    }

    private LoginResponse toChallengeResponse(OtpService.IssuedChallenge issued) {
        return LoginResponse.otpChallenge(
                issued.purpose().name(),
                issued.challengeToken(),
                issued.email(),
                otpService.getOtpTtlSeconds(),
                issued.devOtpPreview()
        );
    }
}
