package com.ecommerce.vendorservice.dto.response;

import com.ecommerce.vendorservice.entity.VendorDocument;
import com.ecommerce.vendorservice.entity.VendorProfile;
import com.ecommerce.vendorservice.entity.VendorStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record VendorProfileResponse(
        Long id,
        Long authUserId,
        String businessName,
        String businessEmail,
        String businessPhone,
        String description,
        String businessType,
        String panNumber,
        boolean gstExempt,
        String gstin,
        String bankAccountHolderName,
        String bankAccountNumber,
        String bankIfscCode,
        String registeredAddress,
        String pickupAddress,
        String governmentIdType,
        String governmentIdNumber,
        String signatoryName,
        VendorStatus status,
        BigDecimal commissionRate,
        String remarks,
        Instant createdAt,
        Instant updatedAt,
        List<VendorDocumentResponse> documents,
        List<String> missingRequiredDocuments
) {
    public static VendorProfileResponse from(
            VendorProfile vendor,
            List<VendorDocument> docs,
            List<String> missingRequiredDocuments) {
        List<VendorDocumentResponse> docDtos = docs.stream()
                .map(VendorDocumentResponse::from)
                .toList();

        return new VendorProfileResponse(
                vendor.getId(),
                vendor.getAuthUserId(),
                vendor.getBusinessName(),
                vendor.getBusinessEmail(),
                vendor.getBusinessPhone(),
                vendor.getDescription(),
                vendor.getBusinessType(),
                vendor.getPanNumber(),
                vendor.isGstExempt(),
                vendor.getGstin(),
                vendor.getBankAccountHolderName(),
                vendor.getBankAccountNumber(),
                vendor.getBankIfscCode(),
                vendor.getRegisteredAddress(),
                vendor.getPickupAddress(),
                vendor.getGovernmentIdType(),
                vendor.getGovernmentIdNumber(),
                vendor.getSignatoryName(),
                vendor.getStatus(),
                vendor.getCommissionRate(),
                vendor.getRemarks(),
                vendor.getCreatedAt(),
                vendor.getUpdatedAt(),
                docDtos,
                missingRequiredDocuments
        );
    }
}
