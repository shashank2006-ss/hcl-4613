package com.ecommerce.orderservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import java.util.List;

@FeignClient(name = "CART-SERVICE")
public interface CartClient {

    record CartItemDto(Long itemId, Long productId, Long vendorId, int quantity) {}
    record CartDto(Long cartId, Long customerId, List<CartItemDto> items) {}

    @GetMapping("/internal/cart/users/{customerId}")
    CartDto getCustomerCart(@PathVariable("customerId") Long customerId);

    @DeleteMapping("/internal/cart/users/{customerId}")
    void clearCustomerCart(@PathVariable("customerId") Long customerId);
}