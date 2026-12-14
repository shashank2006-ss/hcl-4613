package com.ecommerce.vendorservice.dto.request;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record CommissionUpdateRequest(
        @NotNull(message = "Commission rate is required")
        @DecimalMin(value = "0.00", message = "Commission rate cannot be negative")
        @DecimalMax(value = "50.00", message = "Commission rate cannot exceed 50.00%")
        BigDecimal commissionRate
) {
}
