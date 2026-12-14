// File 21: ProductResponse.java
package com.ecommerce.productservice.dto.response;

import com.ecommerce.productservice.entity.Product;
import com.ecommerce.productservice.entity.ProductImage;
import com.ecommerce.productservice.entity.ProductStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record ProductResponse(
        Long id,
        Long vendorId,
        Long categoryId,
        String categoryName,
        String name,
        String description,
        String sku,
        BigDecimal price,
        ProductStatus status,
        List<String> imageUrls,
        Instant createdAt,
        Instant updatedAt
) {
    public static ProductResponse from(Product product, List<ProductImage> images) {
        List<String> urls = images.stream()
                .map(ProductImage::getImageUrl)
                .toList();

        return new ProductResponse(
                product.getId(),
                product.getVendorId(),
                product.getCategory().getId(),
                product.getCategory().getName(),
                product.getName(),
                product.getDescription(),
                product.getSku(),
                product.getPrice(),
                product.getStatus(),
                urls,
                product.getCreatedAt(),
                product.getUpdatedAt()
        );
    }
}