package com.ecommerce.inventoryservice.dto.response;

import com.ecommerce.inventoryservice.entity.Inventory;

public record InventoryResponse(
        Long productId,
        Long vendorId,
        int quantityAvailable,
        int quantityReserved,
        boolean inStock
) {
    public static InventoryResponse from(Inventory inv) {
        return new InventoryResponse(
                inv.getProductId(),
                inv.getVendorId(),
                inv.getQuantityAvailable(),
                inv.getQuantityReserved(),
                inv.getQuantityAvailable() > 0
        );
    }
}