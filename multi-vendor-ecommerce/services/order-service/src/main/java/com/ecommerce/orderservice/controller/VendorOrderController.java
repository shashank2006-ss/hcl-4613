package com.ecommerce.orderservice.controller;

import com.ecommerce.orderservice.config.RoleGuard;
import com.ecommerce.orderservice.dto.request.UpdateSuborderStatusRequest;
import com.ecommerce.orderservice.dto.response.VendorEarningsResponse;
import com.ecommerce.orderservice.dto.response.VendorOrderResponse;
import com.ecommerce.orderservice.entity.OrderStatus;
import com.ecommerce.orderservice.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/vendors/me")
public class VendorOrderController {

    private final OrderService orderService;

    public VendorOrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping("/orders")
    public ResponseEntity<Page<VendorOrderResponse>> listVendorOrders(
            @RequestHeader("X-User-Id") Long authUserId,
            @RequestHeader("X-User-Roles") String rolesHeader,
            @RequestParam(required = false) OrderStatus status,
            @PageableDefault(size = 10) Pageable pageable) {
        RoleGuard.requireRole(rolesHeader, "ROLE_VENDOR");
        return ResponseEntity.ok(orderService.getVendorSuborders(authUserId, status, pageable));
    }

    @PatchMapping("/orders/{id}/status")
    public ResponseEntity<VendorOrderResponse> updateSuborderStatus(
            @RequestHeader("X-User-Id") Long authUserId,
            @RequestHeader("X-User-Roles") String rolesHeader,
            @PathVariable Long id,
            @Valid @RequestBody UpdateSuborderStatusRequest request) {
        RoleGuard.requireRole(rolesHeader, "ROLE_VENDOR");
        return ResponseEntity.ok(orderService.updateVendorSuborderStatus(authUserId, id, request.status()));
    }

    @GetMapping("/earnings")
    public ResponseEntity<VendorEarningsResponse> getEarnings(
            @RequestHeader("X-User-Id") Long authUserId,
            @RequestHeader("X-User-Roles") String rolesHeader) {
        RoleGuard.requireRole(rolesHeader, "ROLE_VENDOR");
        return ResponseEntity.ok(orderService.getVendorEarnings(authUserId));
    }
}