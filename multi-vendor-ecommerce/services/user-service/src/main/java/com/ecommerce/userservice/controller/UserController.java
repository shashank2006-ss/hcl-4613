package com.ecommerce.userservice.controller;

import com.ecommerce.userservice.dto.request.AddressRequest;
import com.ecommerce.userservice.dto.request.ProfileUpdateRequest;
import com.ecommerce.userservice.dto.response.AddressResponse;
import com.ecommerce.userservice.dto.response.UserProfileResponse;
import com.ecommerce.userservice.service.UserProfileService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users/me")
public class UserController {

    private final UserProfileService profileService;

    public UserController(UserProfileService profileService) {
        this.profileService = profileService;
    }

    @GetMapping
    public ResponseEntity<UserProfileResponse> getMyProfile(
            @RequestHeader("X-User-Id") Long authUserId) {
        return ResponseEntity.ok(profileService.getMyProfile(authUserId));
    }

    @PutMapping
    public ResponseEntity<UserProfileResponse> upsertMyProfile(
            @RequestHeader("X-User-Id") Long authUserId,
            @Valid @RequestBody ProfileUpdateRequest request) {
        return ResponseEntity.ok(profileService.upsertMyProfile(authUserId, request));
    }

    @GetMapping("/addresses")
    public ResponseEntity<List<AddressResponse>> listMyAddresses(
            @RequestHeader("X-User-Id") Long authUserId) {
        return ResponseEntity.ok(profileService.listMyAddresses(authUserId));
    }

    @PostMapping("/addresses")
    public ResponseEntity<AddressResponse> createAddress(
            @RequestHeader("X-User-Id") Long authUserId,
            @Valid @RequestBody AddressRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(profileService.createAddress(authUserId, request));
    }

    @PutMapping("/addresses/{id}")
    public ResponseEntity<AddressResponse> updateAddress(
            @RequestHeader("X-User-Id") Long authUserId,
            @PathVariable Long id,
            @Valid @RequestBody AddressRequest request) {
        return ResponseEntity.ok(profileService.updateAddress(authUserId, id, request));
    }

    @DeleteMapping("/addresses/{id}")
    public ResponseEntity<Void> deleteAddress(
            @RequestHeader("X-User-Id") Long authUserId,
            @PathVariable Long id) {
        profileService.deleteAddress(authUserId, id);
        return ResponseEntity.noContent().build();
    }
}