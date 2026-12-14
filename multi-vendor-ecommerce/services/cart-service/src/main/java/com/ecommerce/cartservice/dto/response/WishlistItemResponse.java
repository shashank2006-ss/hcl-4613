package com.ecommerce.cartservice.dto.response;

import java.math.BigDecimal;
import java.time.Instant;

public record WishlistItemResponse(
        Long id,
        Long productId,
        String productName,
        BigDecimal price,
        boolean purchasable,
        Instant createdAt
) {
}