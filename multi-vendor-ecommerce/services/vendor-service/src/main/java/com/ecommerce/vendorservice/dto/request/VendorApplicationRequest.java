package com.ecommerce.vendorservice.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record VendorApplicationRequest(
        @NotBlank(message = "Business name is required")
        @Size(max = 150)
        String businessName,

        @NotBlank(message = "Business email is required")
        @Email(message = "Must be a valid business email")
        @Size(max = 150)
        String businessEmail,

        @NotBlank(message = "Business phone is required")
        @Pattern(regexp = "^[0-9+\\-() ]{7,20}$", message = "Invalid phone format")
        String businessPhone,

        @Size(max = 1000)
        String description
) {
}
