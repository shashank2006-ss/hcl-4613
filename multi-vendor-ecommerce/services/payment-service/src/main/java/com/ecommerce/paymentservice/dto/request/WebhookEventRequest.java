package com.ecommerce.paymentservice.dto.request;

import jakarta.validation.constraints.NotBlank;

public record WebhookEventRequest(
        @NotBlank String eventId,
        @NotBlank String eventType,
        @NotBlank String providerOrderId,
        String providerPaymentId
) {
}