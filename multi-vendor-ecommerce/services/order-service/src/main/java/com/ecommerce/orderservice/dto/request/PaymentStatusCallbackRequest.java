package com.ecommerce.orderservice.dto.request;

import jakarta.validation.constraints.NotBlank;

public record PaymentStatusCallbackRequest(
        @NotBlank String outcome // SUCCESS, FAILED, REFUNDED
) {
}