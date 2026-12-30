package com.ecommerce.vendorservice.dto.response;

import com.ecommerce.vendorservice.entity.DocumentReviewStatus;
import com.ecommerce.vendorservice.entity.VendorDocument;

import java.time.Instant;

public record VendorDocumentResponse(
        Long id,
        String documentType,
        String fileUrl,
        DocumentReviewStatus reviewStatus,
        String reviewRemarks,
        Instant reviewedAt,
        Instant uploadedAt
) {
    public static VendorDocumentResponse from(VendorDocument doc) {
        return new VendorDocumentResponse(
                doc.getId(),
                doc.getDocumentType(),
                doc.getFileUrl(),
                doc.getReviewStatus(),
                doc.getReviewRemarks(),
                doc.getReviewedAt(),
                doc.getUploadedAt()
        );
    }
}
