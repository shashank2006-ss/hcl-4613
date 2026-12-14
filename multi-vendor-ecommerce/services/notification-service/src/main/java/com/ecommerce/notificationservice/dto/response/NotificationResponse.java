package com.ecommerce.notificationservice.dto.response;

import com.ecommerce.notificationservice.entity.Notification;

import java.time.Instant;

public record NotificationResponse(
        Long id,
        Long userId,
        String type,
        String subject,
        String message,
        boolean read,
        Instant readAt,
        Instant createdAt
) {
    public static NotificationResponse from(Notification notification) {
        return new NotificationResponse(
                notification.getId(),
                notification.getUserId(),
                notification.getType(),
                notification.getSubject(),
                notification.getMessage(),
                notification.getReadAt() != null,
                notification.getReadAt(),
                notification.getCreatedAt()
        );
    }
}
