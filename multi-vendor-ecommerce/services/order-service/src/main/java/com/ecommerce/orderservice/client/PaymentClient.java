package com.ecommerce.orderservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import java.math.BigDecimal;

@FeignClient(name = "PAYMENT-SERVICE")
public interface PaymentClient {

    record CreatePaymentRequest(Long orderId, Long customerId, BigDecimal amount,
                                String paymentMethod, String idempotencyKey) {}
    record PaymentInitDto(Long paymentId, String provider, String providerOrderId, String status) {}
    record RefundRequest(BigDecimal amount, String reason) {}

    @PostMapping("/internal/payments/orders")
    PaymentInitDto createPaymentOrder(@RequestBody CreatePaymentRequest request);

    @PostMapping("/internal/payments/orders/{orderId}/refund")
    void triggerRefund(@PathVariable("orderId") Long orderId, @RequestBody RefundRequest request);
}