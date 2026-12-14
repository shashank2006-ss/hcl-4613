package com.ecommerce.vendorservice.dto.response;

import com.ecommerce.vendorservice.entity.VendorProfile;
import com.ecommerce.vendorservice.entity.VendorStatus;

import java.math.BigDecimal;

public record VendorInternalResponse(
        Long id,
        Long authUserId,
        String businessName,
        VendorStatus status,
        BigDecimal commissionRate
) {
    public static VendorInternalResponse from(VendorProfile vendor) {
        return new VendorInternalResponse(
                vendor.getId(),
                vendor.getAuthUserId(),
                vendor.getBusinessName(),
                vendor.getStatus(),
                vendor.getCommissionRate()
        );
    }
}
