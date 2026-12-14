package com.ecommerce.inventoryservice.dto.request;

import jakarta.validation.constraints.NotNull;

public record OrderReservationActionRequest(@NotNull Long orderId) {
}