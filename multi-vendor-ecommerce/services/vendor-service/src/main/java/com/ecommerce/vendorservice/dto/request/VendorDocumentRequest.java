package com.ecommerce.vendorservice.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record VendorDocumentRequest(
        @NotBlank(message = "Document type is required (e.g., GSTIN, PAN)")
        @Size(max = 60)
        String documentType,

        @NotBlank(message = "File URL is required")
        @Size(max = 500)
        String fileUrl
) {
}
