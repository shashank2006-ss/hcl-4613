package com.ecommerce.notificationservice.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SendNotificationRequest(
        @NotNull(message = "userId is required")
        Long userId,

        @NotBlank(message = "type is required")
        @Size(max = 64, message = "type must be at most 64 characters")
        String type,

        @NotBlank(message = "subject is required")
        @Size(max = 255, message = "subject must be at most 255 characters")
        String subject,

        @NotBlank(message = "message is required")
        @Size(max = 4000, message = "message must be at most 4000 characters")
        String message,

        boolean sendEmail
) {
}
