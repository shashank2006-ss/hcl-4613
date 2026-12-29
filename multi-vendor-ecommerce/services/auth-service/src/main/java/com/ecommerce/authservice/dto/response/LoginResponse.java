package com.ecommerce.authservice.dto.response;

public record LoginResponse(
        boolean otpRequired,
        String purpose,
        String challengeToken,
        String email,
        String phoneNumber,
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
        return new LoginResponse(true, purpose, challengeToken, email, null, expiresInSeconds, devOtpPreview, null);
    }

    public static LoginResponse phoneOtpChallenge(
            String challengeToken,
            String phoneNumber,
            long expiresInSeconds,
            String devOtpPreview) {
        return new LoginResponse(true, "PHONE_LOGIN", challengeToken, null, phoneNumber, expiresInSeconds, devOtpPreview, null);
    }

    public static LoginResponse authenticated(AuthResponse auth) {
        return new LoginResponse(false, null, null, auth.email(), auth.phoneNumber(), 0, null, auth);
    }
}
