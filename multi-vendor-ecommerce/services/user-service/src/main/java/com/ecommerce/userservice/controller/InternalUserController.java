package com.ecommerce.userservice.controller;

import com.ecommerce.userservice.dto.response.AddressResponse;
import com.ecommerce.userservice.service.UserProfileService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/internal/users")
public class InternalUserController {

    private final UserProfileService profileService;

    public InternalUserController(UserProfileService profileService) {
        this.profileService = profileService;
    }

    @GetMapping("/{authUserId}/addresses/{addressId}")
    public ResponseEntity<AddressResponse> getAddressForCheckout(
            @PathVariable Long authUserId,
            @PathVariable Long addressId) {
        return ResponseEntity.ok(profileService.getAddressForCheckout(authUserId, addressId));
    }
}