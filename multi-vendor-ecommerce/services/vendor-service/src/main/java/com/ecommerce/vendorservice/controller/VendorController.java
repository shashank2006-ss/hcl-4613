package com.ecommerce.vendorservice.controller;

import com.ecommerce.vendorservice.dto.request.VendorApplicationRequest;
import com.ecommerce.vendorservice.dto.request.VendorDocumentRequest;
import com.ecommerce.vendorservice.dto.response.VendorDocumentResponse;
import com.ecommerce.vendorservice.dto.response.VendorProfileResponse;
import com.ecommerce.vendorservice.service.VendorService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/vendors")
public class VendorController {

    private final VendorService vendorService;

    public VendorController(VendorService vendorService) {
        this.vendorService = vendorService;
    }

    @PostMapping("/applications")
    public ResponseEntity<VendorProfileResponse> submitApplication(
            @RequestHeader("X-User-Id") Long authUserId,
            @Valid @RequestBody VendorApplicationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(vendorService.submitApplication(authUserId, request));
    }

    @GetMapping("/me")
    public ResponseEntity<VendorProfileResponse> getMyProfile(
            @RequestHeader("X-User-Id") Long authUserId) {
        return ResponseEntity.ok(vendorService.getMyProfile(authUserId));
    }

    @PutMapping("/me")
    public ResponseEntity<VendorProfileResponse> updateMyProfile(
            @RequestHeader("X-User-Id") Long authUserId,
            @Valid @RequestBody VendorApplicationRequest request) {
        return ResponseEntity.ok(vendorService.updateMyProfile(authUserId, request));
    }

    @PostMapping("/me/documents")
    public ResponseEntity<VendorDocumentResponse> addDocument(
            @RequestHeader("X-User-Id") Long authUserId,
            @Valid @RequestBody VendorDocumentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(vendorService.addDocument(authUserId, request));
    }
}
