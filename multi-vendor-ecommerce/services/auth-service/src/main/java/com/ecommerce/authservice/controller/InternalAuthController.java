package com.ecommerce.authservice.controller;

import com.ecommerce.authservice.dto.response.UserContactResponse;
import com.ecommerce.authservice.dto.response.UserSummaryResponse;
import com.ecommerce.authservice.service.AuthService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/internal/auth")
public class InternalAuthController {

    private final AuthService authService;

    public InternalAuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/users/{authUserId}/roles")
    public ResponseEntity<UserSummaryResponse> grantVendorRole(@PathVariable Long authUserId) {
        return ResponseEntity.ok(authService.grantVendorRole(authUserId));
    }

    @GetMapping("/users/{authUserId}/contact")
    public ResponseEntity<UserContactResponse> getUserContact(@PathVariable Long authUserId) {
        return ResponseEntity.ok(authService.getUserContact(authUserId));
    }
}
