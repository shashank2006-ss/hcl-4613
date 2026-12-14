package com.ecommerce.orderservice.controller;

import com.ecommerce.orderservice.dto.request.CheckoutRequest;
import com.ecommerce.orderservice.dto.response.OrderResponse;
import com.ecommerce.orderservice.dto.response.VendorOrderResponse;
import com.ecommerce.orderservice.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping("/checkout")
    public ResponseEntity<OrderResponse> checkout(
            @RequestHeader("X-User-Id") Long customerId,
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody CheckoutRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(orderService.checkout(customerId, idempotencyKey, request));
    }

    @GetMapping
    public ResponseEntity<Page<OrderResponse>> listMyOrders(
            @RequestHeader("X-User-Id") Long customerId,
            @PageableDefault(size = 10) Pageable pageable) {
        return ResponseEntity.ok(orderService.getMyOrders(customerId, pageable));
    }

    @GetMapping("/{orderId}")
    public ResponseEntity<OrderResponse> getOrderDetail(
            @RequestHeader("X-User-Id") Long customerId,
            @PathVariable Long orderId) {
        return ResponseEntity.ok(orderService.getMyOrderById(customerId, orderId));
    }

    @GetMapping("/{orderId}/vendor-orders/{vendorOrderId}")
    public ResponseEntity<VendorOrderResponse> getSuborderDetail(
            @RequestHeader("X-User-Id") Long customerId,
            @PathVariable Long orderId,
            @PathVariable Long vendorOrderId) {
        return ResponseEntity.ok(orderService.getMySuborder(customerId, orderId, vendorOrderId));
    }

    @PatchMapping("/{orderId}/cancel")
    public ResponseEntity<OrderResponse> cancelOrder(
            @RequestHeader("X-User-Id") Long customerId,
            @PathVariable Long orderId) {
        return ResponseEntity.ok(orderService.cancelOrder(customerId, orderId));
    }
}