package com.ecommerce.productservice.dto.request;

import jakarta.validation.constraints.NotEmpty;
import java.util.List;

public record BatchProductValidationRequest(
        @NotEmpty(message = "Product IDs list cannot be empty")
        List<Long> productIds
) {
}