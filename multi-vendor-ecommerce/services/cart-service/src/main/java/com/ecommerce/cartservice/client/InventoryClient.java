package com.ecommerce.cartservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "INVENTORY-SERVICE")
public interface InventoryClient {

    record StockInfo(Long productId, Long vendorId, int quantityAvailable, int quantityReserved, boolean inStock) {}

    @GetMapping("/api/inventory/products/{productId}")
    StockInfo getAvailability(@PathVariable("productId") Long productId);
}