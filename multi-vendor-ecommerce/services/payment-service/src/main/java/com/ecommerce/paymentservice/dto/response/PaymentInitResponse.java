package com.ecommerce.paymentservice.dto.response;

import com.ecommerce.paymentservice.entity.Payment;
import com.ecommerce.paymentservice.entity.PaymentStatus;

public record PaymentInitResponse(
        Long paymentId,
        String provider,
        String providerOrderId,
        PaymentStatus status
) {
    public static PaymentInitResponse from(Payment p) {
        return new PaymentInitResponse(p.getId(), p.getProvider(), p.getProviderOrderId(), p.getStatus());
    }
}