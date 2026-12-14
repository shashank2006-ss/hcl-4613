package com.ecommerce.orderservice.dto.request;

import com.ecommerce.orderservice.entity.OrderStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateSuborderStatusRequest(
        @NotNull(message = "New status is required")
        OrderStatus status
) {
}