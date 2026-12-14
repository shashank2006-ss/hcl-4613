package com.ecommerce.productservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "INVENTORY-SERVICE")
public interface InventoryClient {

    record InitRequest(Long productId, Long vendorId, int initialQuantity) {}

    @PostMapping("/internal/inventory/init")
    void initInventory(@RequestBody InitRequest request);
}