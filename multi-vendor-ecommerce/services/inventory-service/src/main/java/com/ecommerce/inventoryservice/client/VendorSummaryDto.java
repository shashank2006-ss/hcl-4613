package com.ecommerce.inventoryservice.client;

import java.math.BigDecimal;

public record VendorSummaryDto(
        Long id,
        Long authUserId,
        String businessName,
        String status,
        BigDecimal commissionRate
) {
}