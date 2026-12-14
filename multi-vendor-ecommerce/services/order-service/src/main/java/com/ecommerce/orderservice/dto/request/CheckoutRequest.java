package com.ecommerce.orderservice.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CheckoutRequest(
        @NotNull(message = "Delivery address ID is required")
        Long addressId,

        @NotBlank(message = "Payment method is required (e.g., RAZORPAY)")
        String paymentMethod
) {
}