package com.ecommerce.paymentservice.dto.response;

import com.ecommerce.paymentservice.entity.Payment;
import com.ecommerce.paymentservice.entity.PaymentStatus;
import java.math.BigDecimal;
import java.time.Instant;

public record PaymentStatusResponse(
        Long paymentId,
        Long orderId,
        Long customerId,
        BigDecimal amount,
        String provider,
        String providerOrderId,
        PaymentStatus status,
        Instant createdAt,
        Instant updatedAt
) {
    public static PaymentStatusResponse from(Payment p) {
        return new PaymentStatusResponse(
                p.getId(), p.getOrderId(), p.getCustomerId(), p.getAmount(),
                p.getProvider(), p.getProviderOrderId(), p.getStatus(),
                p.getCreatedAt(), p.getUpdatedAt()
        );
    }
}