package com.ecommerce.authservice.service;

import com.ecommerce.authservice.dto.request.*;
import com.ecommerce.authservice.dto.response.AuthResponse;
import com.ecommerce.authservice.dto.response.LoginResponse;
import com.ecommerce.authservice.dto.response.UserSummaryResponse;
import com.ecommerce.authservice.entity.*;
import com.ecommerce.authservice.exception.ApiException;
import com.ecommerce.authservice.repository.RefreshTokenRepository;
import com.ecommerce.authservice.repository.RoleRepository;
import com.ecommerce.authservice.repository.UserRepository;
import com.ecommerce.authservice.security.CryptoUtils;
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
    public UserSummaryResponse register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "Email is already registered");
        }

        Role customerRole = roleRepository.findByName(RoleName.ROLE_CUSTOMER)
                .orElseThrow(() -> new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Default role missing"));

        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setAuthProvider(AuthProvider.LOCAL);
        user.setStatus(UserStatus.ACTIVE);
        user.addRole(customerRole);

        User saved = userRepository.save(user);
        return UserSummaryResponse.from(saved);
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

        if (!otpEnabled) {
            return LoginResponse.authenticated(tokenService.issueTokens(user));
        }

        String challengeToken = otpService.issueLoginChallenge(user);
        return LoginResponse.otpChallenge(challengeToken, user.getEmail(), otpService.getOtpTtlSeconds());
    }

    @Transactional
    public AuthResponse verifyLoginOtp(VerifyOtpRequest request) {
        User user = otpService.verifyLoginChallenge(request.challengeToken(), request.otp());
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new ApiException(HttpStatus.FORBIDDEN, "User account is suspended");
        }
        return tokenService.issueTokens(user);
    }

    @Transactional
    public LoginResponse resendLoginOtp(ResendOtpRequest request) {
        String newChallengeToken = otpService.resendLoginChallenge(request.challengeToken());
        return LoginResponse.otpChallenge(newChallengeToken, null, otpService.getOtpTtlSeconds());
    }

    @Transactional
    public void forgotPassword(ForgotPasswordRequest request) {
        String email = request.email().trim().toLowerCase();
        userRepository.findByEmail(email)
                .filter(u -> u.getStatus() == UserStatus.ACTIVE)
                .ifPresent(otpService::issuePasswordResetOtp);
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
}
