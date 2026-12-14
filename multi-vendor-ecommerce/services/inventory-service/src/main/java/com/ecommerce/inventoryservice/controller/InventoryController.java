package com.ecommerce.inventoryservice.controller;

import com.ecommerce.inventoryservice.config.RoleGuard;
import com.ecommerce.inventoryservice.dto.request.StockUpdateRequest;
import com.ecommerce.inventoryservice.dto.response.InventoryResponse;
import com.ecommerce.inventoryservice.service.InventoryService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/inventory")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping("/products/{productId}")
    public ResponseEntity<InventoryResponse> getAvailability(@PathVariable Long productId) {
        return ResponseEntity.ok(inventoryService.getByProductId(productId));
    }

    @PutMapping("/products/{productId}")
    public ResponseEntity<InventoryResponse> updateStock(
            @RequestHeader("X-User-Id") Long authUserId,
            @RequestHeader("X-User-Roles") String rolesHeader,
            @PathVariable Long productId,
            @Valid @RequestBody StockUpdateRequest request) {
        RoleGuard.requireRole(rolesHeader, "ROLE_VENDOR");
        return ResponseEntity.ok(
                inventoryService.updateVendorStock(authUserId, productId, request.quantityAvailable())
        );
    }

    @GetMapping("/me/low-stock")
    public ResponseEntity<List<InventoryResponse>> getLowStock(
            @RequestHeader("X-User-Id") Long authUserId,
            @RequestHeader("X-User-Roles") String rolesHeader,
            @RequestParam(defaultValue = "5") int threshold) {
        RoleGuard.requireRole(rolesHeader, "ROLE_VENDOR");
        return ResponseEntity.ok(inventoryService.getVendorLowStock(authUserId, threshold));
    }
}