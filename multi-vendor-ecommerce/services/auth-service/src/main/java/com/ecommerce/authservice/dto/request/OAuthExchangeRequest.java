package com.ecommerce.authservice.dto.request;

import jakarta.validation.constraints.NotBlank;

public record OAuthExchangeRequest(
        @NotBlank(message = "Exchange code is required")
        String code
) {
}
