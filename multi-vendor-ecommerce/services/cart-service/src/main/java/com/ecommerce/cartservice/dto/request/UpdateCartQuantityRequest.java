package com.ecommerce.cartservice.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record UpdateCartQuantityRequest(
        @Min(value = 1, message = "Quantity must be at least 1")
        @Max(value = 50, message = "Maximum 50 units per item")
        int quantity
) {
}