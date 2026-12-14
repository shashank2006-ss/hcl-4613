package com.ecommerce.inventoryservice.controller;

import com.ecommerce.inventoryservice.dto.request.InitInventoryRequest;
import com.ecommerce.inventoryservice.dto.request.OrderReservationActionRequest;
import com.ecommerce.inventoryservice.dto.request.ReserveStockRequest;
import com.ecommerce.inventoryservice.dto.response.InventoryResponse;
import com.ecommerce.inventoryservice.dto.response.ReservationResponse;
import com.ecommerce.inventoryservice.service.InventoryService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/internal/inventory")
public class InternalInventoryController {

    private final InventoryService inventoryService;

    public InternalInventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @PostMapping("/init")
    public ResponseEntity<InventoryResponse> initInventory(
            @Valid @RequestBody InitInventoryRequest request) {
        return ResponseEntity.ok(inventoryService.initInventory(request));
    }

    @PostMapping("/reserve")
    public ResponseEntity<ReservationResponse> reserveStock(
            @Valid @RequestBody ReserveStockRequest request) {
        return ResponseEntity.ok(inventoryService.reserveStock(request));
    }

    @PostMapping("/confirm")
    public ResponseEntity<Void> confirmReservations(
            @Valid @RequestBody OrderReservationActionRequest request) {
        inventoryService.confirmOrderReservations(request.orderId());
        return ResponseEntity.ok().build();
    }

    @PostMapping("/release")
    public ResponseEntity<Void> releaseReservations(
            @Valid @RequestBody OrderReservationActionRequest request) {
        inventoryService.releaseOrderReservations(request.orderId());
        return ResponseEntity.ok().build();
    }
}