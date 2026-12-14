package com.ecommerce.orderservice.dto.response;

import java.math.BigDecimal;

public record VendorEarningsResponse(
        long totalSuborders,
        BigDecimal grossSales,
        BigDecimal totalCommission,
        BigDecimal netVendorPayable
) {
}