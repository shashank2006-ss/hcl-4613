package com.ecommerce.vendorservice.controller;

import com.ecommerce.vendorservice.dto.request.VendorApplicationRequest;
import com.ecommerce.vendorservice.dto.request.VendorDocumentRequest;
import com.ecommerce.vendorservice.dto.response.VendorDocumentResponse;
import com.ecommerce.vendorservice.dto.response.VendorProfileResponse;
import com.ecommerce.vendorservice.service.VendorDocumentStorageService;
import com.ecommerce.vendorservice.service.VendorService;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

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

    @PostMapping(value = "/me/documents/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<VendorDocumentResponse> uploadDocument(
            @RequestHeader("X-User-Id") Long authUserId,
            @RequestParam("documentType") String documentType,
            @RequestParam("file") MultipartFile file) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(vendorService.uploadDocumentFile(authUserId, documentType, file));
    }

    @GetMapping("/documents/file/{filename}")
    public ResponseEntity<Resource> viewDocument(
            @RequestHeader("X-User-Id") Long authUserId,
            @RequestHeader(value = "X-User-Roles", defaultValue = "") String rolesHeader,
            @PathVariable String filename) {
        VendorDocumentStorageService.StoredDocument doc =
                vendorService.loadDocumentForViewer(authUserId, rolesHeader, filename);
        return ResponseEntity.ok()
                .contentType(doc.mediaType())
                .body(doc.resource());
    }
}
