package com.ecommerce.orderservice.controller;

import com.ecommerce.orderservice.config.RoleGuard;
import com.ecommerce.orderservice.dto.response.OrderResponse;
import com.ecommerce.orderservice.entity.OrderStatus;
import com.ecommerce.orderservice.service.OrderService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/orders")
public class AdminOrderController {

    private final OrderService orderService;

    public AdminOrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping
    public ResponseEntity<Page<OrderResponse>> listAllOrders(
            @RequestHeader("X-User-Roles") String rolesHeader,
            @RequestParam(required = false) OrderStatus status,
            @PageableDefault(size = 20) Pageable pageable) {
        RoleGuard.requireRole(rolesHeader, "ROLE_ADMIN");
        return ResponseEntity.ok(orderService.listAllOrdersAdmin(status, pageable));
    }
}