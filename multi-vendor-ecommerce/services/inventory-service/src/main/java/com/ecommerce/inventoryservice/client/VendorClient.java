package com.ecommerce.inventoryservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "VENDOR-SERVICE")
public interface VendorClient {

    @GetMapping("/internal/vendors/by-auth-user/{authUserId}")
    VendorSummaryDto getVendorByAuthUserId(@PathVariable("authUserId") Long authUserId);
}