package com.ecommerce.vendorservice.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record VendorDecisionRequest(
        @NotNull(message = "Decision is required (APPROVE, REJECT, or SUSPEND)")
        VendorDecision decision,

        @Size(max = 500)
        String remarks
) {
}
