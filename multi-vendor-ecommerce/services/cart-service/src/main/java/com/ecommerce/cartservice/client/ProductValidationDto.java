package com.ecommerce.cartservice.client;

import java.math.BigDecimal;

public record ProductValidationDto(
        Long id,
        Long vendorId,
        String name,
        String sku,
        BigDecimal price,
        String status,
        boolean purchasable
) {
}