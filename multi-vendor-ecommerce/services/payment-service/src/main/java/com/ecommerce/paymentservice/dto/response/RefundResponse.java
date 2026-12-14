package com.ecommerce.paymentservice.dto.response;

import com.ecommerce.paymentservice.entity.Refund;
import com.ecommerce.paymentservice.entity.RefundStatus;
import java.math.BigDecimal;
import java.time.Instant;

public record RefundResponse(
        Long id,
        Long paymentId,
        BigDecimal amount,
        String reason,
        RefundStatus status,
        Instant createdAt
) {
    public static RefundResponse from(Refund r) {
        return new RefundResponse(
                r.getId(), r.getPayment().getId(), r.getAmount(),
                r.getReason(), r.getStatus(), r.getCreatedAt()
        );
    }
}