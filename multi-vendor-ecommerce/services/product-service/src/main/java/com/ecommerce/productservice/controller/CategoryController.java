package com.ecommerce.productservice.controller;

import com.ecommerce.productservice.config.RoleGuard;
import com.ecommerce.productservice.dto.request.CategoryRequest;
import com.ecommerce.productservice.dto.response.CategoryResponse;
import com.ecommerce.productservice.service.CategoryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/categories")
public class CategoryController {

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping
    public ResponseEntity<List<CategoryResponse>> listActiveCategories() {
        return ResponseEntity.ok(categoryService.listActiveCategories());
    }

    @PostMapping
    public ResponseEntity<CategoryResponse> createCategory(
            @RequestHeader("X-User-Roles") String rolesHeader,
            @Valid @RequestBody CategoryRequest request) {
        RoleGuard.requireRole(rolesHeader, "ROLE_ADMIN");
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(categoryService.createCategory(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<CategoryResponse> updateCategory(
            @RequestHeader("X-User-Roles") String rolesHeader,
            @PathVariable Long id,
            @Valid @RequestBody CategoryRequest request) {
        RoleGuard.requireRole(rolesHeader, "ROLE_ADMIN");
        return ResponseEntity.ok(categoryService.updateCategory(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deactivateCategory(
            @RequestHeader("X-User-Roles") String rolesHeader,
            @PathVariable Long id) {
        RoleGuard.requireRole(rolesHeader, "ROLE_ADMIN");
        categoryService.deactivateCategory(id);
        return ResponseEntity.noContent().build();
    }
}