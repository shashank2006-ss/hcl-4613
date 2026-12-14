package com.ecommerce.orderservice.dto.response;

import com.ecommerce.orderservice.entity.OrderStatus;

public record OrderItemVerificationResponse(
        Long orderItemId,
        Long productId,
        Long customerId,
        OrderStatus suborderStatus,
        boolean eligibleForReview
) {
}