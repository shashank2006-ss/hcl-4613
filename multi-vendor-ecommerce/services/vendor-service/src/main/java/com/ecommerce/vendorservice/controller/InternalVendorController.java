package com.ecommerce.vendorservice.controller;

import com.ecommerce.vendorservice.dto.response.VendorInternalResponse;
import com.ecommerce.vendorservice.service.VendorService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/internal/vendors")
public class InternalVendorController {

    private final VendorService vendorService;

    public InternalVendorController(VendorService vendorService) {
        this.vendorService = vendorService;
    }

    @GetMapping("/by-auth-user/{authUserId}")
    public ResponseEntity<VendorInternalResponse> getByAuthUserId(@PathVariable Long authUserId) {
        return ResponseEntity.ok(vendorService.getInternalByAuthUserId(authUserId));
    }

    @GetMapping("/{vendorId}")
    public ResponseEntity<VendorInternalResponse> getById(@PathVariable Long vendorId) {
        return ResponseEntity.ok(vendorService.getInternalById(vendorId));
    }
}
