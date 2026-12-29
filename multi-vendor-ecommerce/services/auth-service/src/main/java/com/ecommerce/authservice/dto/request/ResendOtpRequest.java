package com.ecommerce.authservice.dto.request;

import jakarta.validation.constraints.NotBlank;

public record ResendOtpRequest(
        @NotBlank(message = "Challenge token is required")
        String challengeToken
) {
}
