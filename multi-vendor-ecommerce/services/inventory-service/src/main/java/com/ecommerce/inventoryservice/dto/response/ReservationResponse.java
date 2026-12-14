package com.ecommerce.inventoryservice.dto.response;

import com.ecommerce.inventoryservice.entity.ReservationStatus;
import java.time.Instant;

public record ReservationResponse(
        Long orderId,
        ReservationStatus status,
        Instant expiresAt,
        int reservedItemsCount
) {
}