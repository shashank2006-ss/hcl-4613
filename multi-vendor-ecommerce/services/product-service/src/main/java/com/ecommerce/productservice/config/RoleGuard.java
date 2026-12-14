package com.ecommerce.productservice.config;

import com.ecommerce.productservice.exception.ApiException;
import org.springframework.http.HttpStatus;

import java.util.Arrays;

public final class RoleGuard {

    private RoleGuard() {
    }

    public static void requireRole(String rolesHeader, String requiredRole) {
        boolean matched = rolesHeader != null && Arrays.stream(rolesHeader.split(","))
                .map(String::trim)
                .anyMatch(requiredRole::equals);
        if (!matched) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Requires role: " + requiredRole);
        }
    }
}