package com.ecommerce.authservice.dto.response;

public record UserContactResponse(
        Long id,
        String email,
        String phoneNumber
) {
}
