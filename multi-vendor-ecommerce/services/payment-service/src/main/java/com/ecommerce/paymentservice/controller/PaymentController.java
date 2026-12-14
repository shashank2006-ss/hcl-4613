package com.ecommerce.paymentservice.controller;

import com.ecommerce.paymentservice.config.RoleGuard;
import com.ecommerce.paymentservice.dto.request.RefundRequest;
import com.ecommerce.paymentservice.dto.request.VerifyPaymentRequest;
import com.ecommerce.paymentservice.dto.response.PaymentStatusResponse;
import com.ecommerce.paymentservice.dto.response.RefundResponse;
import com.ecommerce.paymentservice.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.Map;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/verify")
    public ResponseEntity<PaymentStatusResponse> verifyPayment(
            @RequestHeader("X-User-Id") Long customerId,
            @Valid @RequestBody VerifyPaymentRequest request) {
        return ResponseEntity.ok(paymentService.verifyClientPayment(customerId, request));
    }

    @PostMapping("/webhook")
    public ResponseEntity<Map<String, String>> handleWebhook(
            @RequestBody String rawBody,
            @RequestHeader(value = "X-Razorpay-Signature", required = false) String signature) {
        paymentService.processWebhook(rawBody, signature);
        return ResponseEntity.ok(Map.of("status", "ok"));
    }

    @GetMapping("/orders/{orderId}")
    public ResponseEntity<PaymentStatusResponse> getPaymentStatus(
            @RequestHeader("X-User-Id") Long userId,
            @RequestHeader("X-User-Roles") String rolesHeader,
            @PathVariable Long orderId) {
        boolean isAdmin = rolesHeader != null && Arrays.stream(rolesHeader.split(","))
                .map(String::trim)
                .anyMatch("ROLE_ADMIN"::equals);
        return ResponseEntity.ok(paymentService.getPaymentByOrderId(userId, isAdmin, orderId));
    }

    @PostMapping("/{paymentId}/refunds")
    public ResponseEntity<RefundResponse> initiateRefund(
            @RequestHeader("X-User-Roles") String rolesHeader,
            @PathVariable Long paymentId,
            @Valid @RequestBody RefundRequest request) {
        RoleGuard.requireRole(rolesHeader, "ROLE_ADMIN");
        return ResponseEntity.ok(paymentService.initiateRefund(paymentId, request));
    }
}