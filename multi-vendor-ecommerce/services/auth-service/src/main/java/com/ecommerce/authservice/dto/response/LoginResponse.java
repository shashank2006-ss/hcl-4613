package com.ecommerce.authservice.dto.response;

public record LoginResponse(
        boolean otpRequired,
        String purpose,
        String challengeToken,
        String email,
        long otpExpiresInSeconds,
        String devOtpPreview,
        AuthResponse auth
) {
    public static LoginResponse otpChallenge(
            String purpose,
            String challengeToken,
            String email,
            long expiresInSeconds,
            String devOtpPreview) {
        return new LoginResponse(true, purpose, challengeToken, email, expiresInSeconds, devOtpPreview, null);
    }

    public static LoginResponse authenticated(AuthResponse auth) {
        return new LoginResponse(false, null, null, auth.email(), 0, null, auth);
    }
}
