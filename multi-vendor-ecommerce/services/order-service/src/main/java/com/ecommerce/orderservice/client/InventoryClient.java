package com.ecommerce.orderservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import java.util.List;

@FeignClient(name = "INVENTORY-SERVICE")
public interface InventoryClient {

    record ReserveItem(Long productId, int quantity) {}
    record ReserveRequest(Long orderId, List<ReserveItem> items) {}
    record OrderActionRequest(Long orderId) {}

    @PostMapping("/internal/inventory/reserve")
    void reserveStock(@RequestBody ReserveRequest request);

    @PostMapping("/internal/inventory/confirm")
    void confirmReservations(@RequestBody OrderActionRequest request);

    @PostMapping("/internal/inventory/release")
    void releaseReservations(@RequestBody OrderActionRequest request);
}