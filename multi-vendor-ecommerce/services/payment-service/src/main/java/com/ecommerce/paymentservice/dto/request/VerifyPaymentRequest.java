package com.ecommerce.paymentservice.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record VerifyPaymentRequest(
        @NotNull Long orderId,
        @NotBlank String providerOrderId,
        @NotBlank String providerPaymentId,
        @NotBlank String signature
) {
}