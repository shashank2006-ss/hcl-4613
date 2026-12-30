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
        String description,

        @NotBlank(message = "Business type is required")
        @Size(max = 30)
        String businessType,

        @NotBlank(message = "PAN number is required")
        @Size(max = 20)
        String panNumber,

        boolean gstExempt,

        @Size(max = 20)
        String gstin,

        @NotBlank(message = "Bank account holder name is required")
        @Size(max = 120)
        String bankAccountHolderName,

        @NotBlank(message = "Bank account number is required")
        @Size(max = 30)
        String bankAccountNumber,

        @NotBlank(message = "Bank IFSC code is required")
        @Size(max = 15)
        String bankIfscCode,

        @NotBlank(message = "Registered business address is required")
        @Size(max = 500)
        String registeredAddress,

        @NotBlank(message = "Pickup address is required")
        @Size(max = 500)
        String pickupAddress,

        @NotBlank(message = "Government ID type is required")
        @Size(max = 30)
        String governmentIdType,

        @NotBlank(message = "Government ID number is required")
        @Size(max = 40)
        String governmentIdNumber,

        @NotBlank(message = "Authorized signatory name is required")
        @Size(max = 120)
        String signatoryName
) {
}
