package com.ecommerce.authservice.dto.response;

public record LoginResponse(
        boolean otpRequired,
        String challengeToken,
        String email,
        long otpExpiresInSeconds,
        AuthResponse auth
) {
    public static LoginResponse otpChallenge(String challengeToken, String email, long expiresInSeconds) {
        return new LoginResponse(true, challengeToken, email, expiresInSeconds, null);
    }

    public static LoginResponse authenticated(AuthResponse auth) {
        return new LoginResponse(false, null, auth.email(), 0, auth);
    }
}
