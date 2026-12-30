package com.ecommerce.vendorservice.dto.request;

import com.ecommerce.vendorservice.entity.DocumentReviewStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record DocumentReviewRequest(
        @NotNull(message = "Review status is required")
        DocumentReviewStatus status,

        @Size(max = 300)
        String remarks
) {
}
