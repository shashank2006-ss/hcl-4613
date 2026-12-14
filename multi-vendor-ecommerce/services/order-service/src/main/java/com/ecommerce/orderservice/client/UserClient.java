package com.ecommerce.orderservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "USER-SERVICE")
public interface UserClient {

    record AddressDto(Long id, String line1, String line2, String city, String state,
                      String postalCode, String country, boolean isDefault) {}

    @GetMapping("/internal/users/{authUserId}/addresses/{addressId}")
    AddressDto getAddressForCheckout(@PathVariable("authUserId") Long authUserId,
                                     @PathVariable("addressId") Long addressId);
}