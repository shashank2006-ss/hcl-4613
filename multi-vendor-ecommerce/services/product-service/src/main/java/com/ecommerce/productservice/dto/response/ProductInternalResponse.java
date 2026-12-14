// File 22: ProductInternalResponse.java (used by Cart & Order Services via OpenFeign)
package com.ecommerce.productservice.dto.response;

import com.ecommerce.productservice.entity.Product;
import com.ecommerce.productservice.entity.ProductStatus;

import java.math.BigDecimal;

public record ProductInternalResponse(
        Long id,
        Long vendorId,
        String name,
        String sku,
        BigDecimal price,
        ProductStatus status,
        boolean purchasable
) {
    public static ProductInternalResponse from(Product product) {
        boolean purchasable = product.getStatus() == ProductStatus.ACTIVE
                && product.getCategory().isActive();

        return new ProductInternalResponse(
                product.getId(),
                product.getVendorId(),
                product.getName(),
                product.getSku(),
                product.getPrice(),
                product.getStatus(),
                purchasable
        );
    }
}