package com.ecommerce.vendorservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

@FeignClient(name = "AUTH-SERVICE")
public interface AuthClient {

    @PostMapping("/internal/auth/users/{authUserId}/roles")
    void grantVendorRole(@PathVariable("authUserId") Long authUserId);
}
