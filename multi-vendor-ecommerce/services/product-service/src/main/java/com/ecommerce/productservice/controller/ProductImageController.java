package com.ecommerce.productservice.controller;

import com.ecommerce.productservice.config.RoleGuard;
import com.ecommerce.productservice.service.ProductImageStorageService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/api/products/images")
public class ProductImageController {

    private final ProductImageStorageService storageService;
    private final String publicGatewayBaseUrl;

    public ProductImageController(
            ProductImageStorageService storageService,
            @Value("${app.public-gateway-url:http://localhost:8080}") String publicGatewayBaseUrl) {
        this.storageService = storageService;
        this.publicGatewayBaseUrl = publicGatewayBaseUrl.replaceAll("/+$", "");
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, String>> uploadImage(
            @RequestHeader("X-User-Roles") String rolesHeader,
            @RequestParam("file") MultipartFile file) {
        RoleGuard.requireRole(rolesHeader, "ROLE_VENDOR");
        String filename = storageService.storeImage(file);
        String imageUrl = publicGatewayBaseUrl + "/api/products/images/" + filename;
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("imageUrl", imageUrl));
    }

    @GetMapping("/{filename}")
    public ResponseEntity<Resource> getImage(@PathVariable String filename) {
        ProductImageStorageService.StoredImage image = storageService.loadImage(filename);
        return ResponseEntity.ok()
                .contentType(image.mediaType())
                .cacheControl(CacheControl.maxAge(7, TimeUnit.DAYS))
                .body(image.resource());
    }
}
