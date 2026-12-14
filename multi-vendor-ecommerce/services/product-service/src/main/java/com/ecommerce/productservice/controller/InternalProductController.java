package com.ecommerce.productservice.controller;

import com.ecommerce.productservice.dto.request.BatchProductValidationRequest;
import com.ecommerce.productservice.dto.response.ProductInternalResponse;
import com.ecommerce.productservice.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/internal/products")
public class InternalProductController {

    private final ProductService productService;

    public InternalProductController(ProductService productService) {
        this.productService = productService;
    }

    @PostMapping("/batch-validate")
    public ResponseEntity<List<ProductInternalResponse>> batchValidate(
            @Valid @RequestBody BatchProductValidationRequest request) {
        return ResponseEntity.ok(productService.batchValidate(request.productIds()));
    }
}