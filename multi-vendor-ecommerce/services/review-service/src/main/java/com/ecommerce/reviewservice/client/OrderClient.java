package com.ecommerce.reviewservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "ORDER-SERVICE")
public interface OrderClient {

    @GetMapping("/internal/orders/items/{orderItemId}/verify")
    OrderItemVerificationDto verifyOrderItem(
            @PathVariable("orderItemId") Long orderItemId,
            @RequestParam("customerId") Long customerId
    );

    record OrderItemVerificationDto(
            Long orderItemId,
            Long productId,
            Long customerId,
            String suborderStatus,
            boolean eligibleForReview
    ) {
    }
}
