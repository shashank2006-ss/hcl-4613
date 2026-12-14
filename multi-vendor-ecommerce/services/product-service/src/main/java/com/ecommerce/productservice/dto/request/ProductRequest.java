package com.ecommerce.productservice.dto.request;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.List;

public record ProductRequest(
        @NotBlank(message = "Product name is required")
        @Size(max = 180)
        String name,

        @Size(max = 2000)
        String description,

        @NotNull(message = "Category ID is required")
        Long categoryId,

        @NotNull(message = "Price is required")
        @DecimalMin(value = "0.01", message = "Price must be greater than zero")
        BigDecimal price,

        @NotBlank(message = "SKU is required")
        @Size(max = 64)
        String sku,

        List<String> imageUrls
) {
}