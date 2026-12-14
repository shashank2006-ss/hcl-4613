package com.ecommerce.cartservice.dto.response;

import java.math.BigDecimal;

public record CartItemResponse(
        Long itemId,
        Long productId,
        Long vendorId,
        String productName,
        String sku,
        BigDecimal unitPrice,
        int quantity,
        BigDecimal lineTotal,
        boolean purchasable
) {
}