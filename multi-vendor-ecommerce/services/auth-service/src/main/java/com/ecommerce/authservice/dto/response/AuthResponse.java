package com.ecommerce.authservice.dto.response;

import java.util.List;

public record AuthResponse(
        String accessToken,
        String refreshToken,
        String tokenType,
        long expiresInSeconds,
        Long userId,
        String email,
        String phoneNumber,
        List<String> roles
) {
}
