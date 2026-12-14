
package com.ecommerce.productservice.dto.request;

import com.ecommerce.productservice.entity.ProductStatus;
import jakarta.validation.constraints.NotNull;

public record ProductModerationRequest(
        @NotNull(message = "Product status is required")
        ProductStatus status
) {
}