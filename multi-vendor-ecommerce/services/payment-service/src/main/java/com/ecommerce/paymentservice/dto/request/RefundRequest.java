package com.ecommerce.paymentservice.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import java.math.BigDecimal;

public record RefundRequest(
        @DecimalMin("0.01") BigDecimal amount,
        @NotBlank String reason
) {
}