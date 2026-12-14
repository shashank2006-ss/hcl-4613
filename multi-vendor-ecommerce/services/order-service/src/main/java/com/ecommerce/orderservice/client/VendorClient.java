package com.ecommerce.orderservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import java.math.BigDecimal;

@FeignClient(name = "VENDOR-SERVICE")
public interface VendorClient {

    record VendorDto(Long id, Long authUserId, String businessName, String status, BigDecimal commissionRate) {}

    @GetMapping("/internal/vendors/by-auth-user/{authUserId}")
    VendorDto getByAuthUserId(@PathVariable("authUserId") Long authUserId);

    @GetMapping("/internal/vendors/{vendorId}")
    VendorDto getByVendorId(@PathVariable("vendorId") Long vendorId);
}