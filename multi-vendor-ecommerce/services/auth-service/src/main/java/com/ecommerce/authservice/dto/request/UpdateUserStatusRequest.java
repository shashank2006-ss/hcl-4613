package com.ecommerce.authservice.dto.request;

import com.ecommerce.authservice.entity.UserStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateUserStatusRequest(
        @NotNull(message = "User status is required (ACTIVE or SUSPENDED)")
        UserStatus status
) {
}