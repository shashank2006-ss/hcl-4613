package com.ecommerce.authservice.controller;

import com.ecommerce.authservice.dto.request.*;
import com.ecommerce.authservice.dto.response.AuthResponse;
import com.ecommerce.authservice.dto.response.LoginResponse;
import com.ecommerce.authservice.service.AuthService;
import com.ecommerce.authservice.service.OAuthService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final OAuthService oAuthService;
    private final String googleClientId;

    public AuthController(
            AuthService authService,
            OAuthService oAuthService,
            @Value("${spring.security.oauth2.client.registration.google.client-id:}") String googleClientId) {
        this.authService = authService;
        this.oAuthService = oAuthService;
        this.googleClientId = googleClientId;
    }

    @PostMapping("/register")
    public ResponseEntity<LoginResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/phone/send-otp")
    public ResponseEntity<LoginResponse> sendPhoneOtp(@Valid @RequestBody PhoneOtpSendRequest request) {
        return ResponseEntity.ok(authService.sendPhoneLoginOtp(request));
    }

    @PostMapping("/phone/verify-otp")
    public ResponseEntity<AuthResponse> verifyPhoneOtp(@Valid @RequestBody PhoneOtpVerifyRequest request) {
        return ResponseEntity.ok(authService.verifyPhoneLoginOtp(request));
    }

    @PostMapping("/phone/resend-otp")
    public ResponseEntity<LoginResponse> resendPhoneOtp(@Valid @RequestBody ResendOtpRequest request) {
        return ResponseEntity.ok(authService.resendPhoneLoginOtp(request));
    }

    @PostMapping("/login-otp")
    public ResponseEntity<LoginResponse> requestLoginOtp(@Valid @RequestBody ForgotPasswordRequest request) {
        return ResponseEntity.ok(authService.requestPasswordlessLoginOtp(request));
    }

    @PostMapping("/verify-otp")
    public ResponseEntity<AuthResponse> verifyOtp(@Valid @RequestBody VerifyOtpRequest request) {
        return ResponseEntity.ok(authService.verifyOtp(request));
    }

    @PostMapping("/resend-otp")
    public ResponseEntity<LoginResponse> resendOtp(@Valid @RequestBody ResendOtpRequest request) {
        return ResponseEntity.ok(authService.resendOtp(request));
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<Map<String, Object>> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        String devPreview = authService.forgotPassword(request);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("message", "If an active account exists for this email, a 6-digit reset OTP has been sent.");
        if (devPreview != null) {
            body.put("devOtpPreview", devPreview);
        }
        return ResponseEntity.ok(body);
    }

    @PostMapping("/reset-password")
    public ResponseEntity<Map<String, String>> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPassword(request);
        return ResponseEntity.ok(Map.of("message", "Password reset successfully. Please sign in."));
    }

    @PostMapping("/oauth2/exchange")
    public ResponseEntity<AuthResponse> exchangeOAuthCode(@Valid @RequestBody OAuthExchangeRequest request) {
        return ResponseEntity.ok(oAuthService.exchangeCode(request.code()));
    }

    @GetMapping("/oauth2/providers")
    public ResponseEntity<Map<String, Boolean>> getConfiguredProviders() {
        return ResponseEntity.ok(Map.of(
                "google", isConfigured(googleClientId, "replace-with-google-client-id")
        ));
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return ResponseEntity.ok(authService.refresh(request));
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> logout(@Valid @RequestBody RefreshTokenRequest request) {
        authService.logout(request);
        return ResponseEntity.ok(Map.of("message", "Logged out successfully"));
    }

    private boolean isConfigured(String clientId, String placeholder) {
        return clientId != null && !clientId.isBlank() && !placeholder.equals(clientId);
    }
}
