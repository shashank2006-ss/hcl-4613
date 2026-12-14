package com.ecommerce.paymentservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "ORDER-SERVICE")
public interface OrderClient {

    record PaymentStatusCallback(String outcome) {}

    @PostMapping("/internal/orders/{orderId}/payment-status")
    void notifyPaymentOutcome(@PathVariable("orderId") Long orderId,
                              @RequestBody PaymentStatusCallback request);
}