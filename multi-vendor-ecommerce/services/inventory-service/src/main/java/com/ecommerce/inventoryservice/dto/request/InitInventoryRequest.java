package com.ecommerce.inventoryservice.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record InitInventoryRequest(
        @NotNull Long productId,
        @NotNull Long vendorId,
        @Min(0) int initialQuantity
) {
}