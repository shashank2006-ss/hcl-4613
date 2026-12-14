package com.ecommerce.cartservice.dto.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record CartResponse(
        Long cartId,
        Long customerId,
        List<CartItemResponse> items,
        int totalQuantity,
        BigDecimal cartTotal,
        Instant updatedAt
) {
}