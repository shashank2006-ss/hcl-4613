package com.ecommerce.productservice.controller;

import com.ecommerce.productservice.config.RoleGuard;
import com.ecommerce.productservice.dto.request.ProductModerationRequest;
import com.ecommerce.productservice.dto.response.ProductResponse;
import com.ecommerce.productservice.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/products")
public class AdminProductController {

    private final ProductService productService;

    public AdminProductController(ProductService productService) {
        this.productService = productService;
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ProductResponse> moderateProduct(
            @RequestHeader("X-User-Roles") String rolesHeader,
            @PathVariable Long id,
            @Valid @RequestBody ProductModerationRequest request) {
        RoleGuard.requireRole(rolesHeader, "ROLE_ADMIN");
        return ResponseEntity.ok(productService.moderateProduct(id, request.status()));
    }
}