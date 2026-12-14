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
        VendorStatus status,
        BigDecimal commissionRate,
        String remarks,
        Instant createdAt,
        Instant updatedAt,
        List<VendorDocumentResponse> documents
) {
    public static VendorProfileResponse from(VendorProfile vendor, List<VendorDocument> docs) {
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
                vendor.getStatus(),
                vendor.getCommissionRate(),
                vendor.getRemarks(),
                vendor.getCreatedAt(),
                vendor.getUpdatedAt(),
                docDtos
        );
    }
}
