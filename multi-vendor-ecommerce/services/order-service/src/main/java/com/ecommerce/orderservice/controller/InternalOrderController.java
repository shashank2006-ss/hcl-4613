package com.ecommerce.orderservice.controller;

import com.ecommerce.orderservice.dto.request.PaymentStatusCallbackRequest;
import com.ecommerce.orderservice.dto.response.OrderItemVerificationResponse;
import com.ecommerce.orderservice.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/internal/orders")
public class InternalOrderController {

    private final OrderService orderService;

    public InternalOrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping("/{orderId}/payment-status")
    public ResponseEntity<Void> handlePaymentOutcome(
            @PathVariable Long orderId,
            @Valid @RequestBody PaymentStatusCallbackRequest request) {
        orderService.handlePaymentOutcome(orderId, request.outcome());
        return ResponseEntity.ok().build();
    }

    @GetMapping("/items/{orderItemId}/verify")
    public ResponseEntity<OrderItemVerificationResponse> verifyOrderItem(
            @RequestParam Long customerId,
            @PathVariable Long orderItemId) {
        return ResponseEntity.ok(orderService.verifyOrderItemForReview(customerId, orderItemId));
    }
}