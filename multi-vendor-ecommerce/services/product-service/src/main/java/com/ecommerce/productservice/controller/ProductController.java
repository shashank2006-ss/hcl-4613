package com.ecommerce.productservice.controller;

import com.ecommerce.productservice.config.RoleGuard;
import com.ecommerce.productservice.dto.request.ProductRequest;
import com.ecommerce.productservice.dto.response.ProductResponse;
import com.ecommerce.productservice.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping
    public ResponseEntity<Page<ProductResponse>> browseProducts(
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Long vendorId,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) String q,
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(
                productService.searchActiveProducts(categoryId, vendorId, minPrice, maxPrice, q, pageable)
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProductResponse> getProduct(@PathVariable Long id) {
        return ResponseEntity.ok(productService.getActiveProductById(id));
    }

    @GetMapping("/me")
    public ResponseEntity<Page<ProductResponse>> getMyProducts(
            @RequestHeader("X-User-Id") Long authUserId,
            @RequestHeader("X-User-Roles") String rolesHeader,
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        RoleGuard.requireRole(rolesHeader, "ROLE_VENDOR");
        return ResponseEntity.ok(productService.getMyProducts(authUserId, pageable));
    }

    @PostMapping
    public ResponseEntity<ProductResponse> createProduct(
            @RequestHeader("X-User-Id") Long authUserId,
            @RequestHeader("X-User-Roles") String rolesHeader,
            @Valid @RequestBody ProductRequest request) {
        RoleGuard.requireRole(rolesHeader, "ROLE_VENDOR");
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(productService.createProduct(authUserId, request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ProductResponse> updateProduct(
            @RequestHeader("X-User-Id") Long authUserId,
            @RequestHeader("X-User-Roles") String rolesHeader,
            @PathVariable Long id,
            @Valid @RequestBody ProductRequest request) {
        RoleGuard.requireRole(rolesHeader, "ROLE_VENDOR");
        return ResponseEntity.ok(productService.updateProduct(authUserId, id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deactivateProduct(
            @RequestHeader("X-User-Id") Long authUserId,
            @RequestHeader("X-User-Roles") String rolesHeader,
            @PathVariable Long id) {
        RoleGuard.requireRole(rolesHeader, "ROLE_VENDOR");
        productService.deactivateProduct(authUserId, id);
        return ResponseEntity.noContent().build();
    }
}