package com.ecommerce.vendorservice.controller;

import com.ecommerce.vendorservice.dto.request.CommissionUpdateRequest;
import com.ecommerce.vendorservice.dto.request.DocumentReviewRequest;
import com.ecommerce.vendorservice.dto.request.VendorDecisionRequest;
import com.ecommerce.vendorservice.dto.response.VendorDocumentResponse;
import com.ecommerce.vendorservice.dto.response.VendorProfileResponse;
import com.ecommerce.vendorservice.entity.VendorStatus;
import com.ecommerce.vendorservice.exception.ApiException;
import com.ecommerce.vendorservice.service.VendorService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;

@RestController
@RequestMapping("/api/admin/vendors")
public class AdminVendorController {

    private final VendorService vendorService;

    public AdminVendorController(VendorService vendorService) {
        this.vendorService = vendorService;
    }

    @GetMapping
    public ResponseEntity<Page<VendorProfileResponse>> listVendors(
            @RequestHeader("X-User-Roles") String rolesHeader,
            @RequestParam(required = false) VendorStatus status,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        requireAdmin(rolesHeader);
        return ResponseEntity.ok(vendorService.listVendors(status, pageable));
    }

    @PatchMapping("/{id}/decision")
    public ResponseEntity<VendorProfileResponse> decideVendor(
            @RequestHeader("X-User-Roles") String rolesHeader,
            @PathVariable Long id,
            @Valid @RequestBody VendorDecisionRequest request) {
        requireAdmin(rolesHeader);
        return ResponseEntity.ok(vendorService.decideVendor(id, request));
    }

    @PatchMapping("/{id}/commission")
    public ResponseEntity<VendorProfileResponse> updateCommission(
            @RequestHeader("X-User-Roles") String rolesHeader,
            @PathVariable Long id,
            @Valid @RequestBody CommissionUpdateRequest request) {
        requireAdmin(rolesHeader);
        return ResponseEntity.ok(vendorService.updateCommission(id, request.commissionRate()));
    }

    @PatchMapping("/{vendorId}/documents/{documentId}/review")
    public ResponseEntity<VendorDocumentResponse> reviewDocument(
            @RequestHeader("X-User-Roles") String rolesHeader,
            @PathVariable Long vendorId,
            @PathVariable Long documentId,
            @Valid @RequestBody DocumentReviewRequest request) {
        requireAdmin(rolesHeader);
        return ResponseEntity.ok(vendorService.reviewDocument(vendorId, documentId, request));
    }

    private void requireAdmin(String rolesHeader) {
        boolean isAdmin = rolesHeader != null && Arrays.stream(rolesHeader.split(","))
                .map(String::trim)
                .anyMatch("ROLE_ADMIN"::equals);
        if (!isAdmin) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Admin role required");
        }
    }
}
