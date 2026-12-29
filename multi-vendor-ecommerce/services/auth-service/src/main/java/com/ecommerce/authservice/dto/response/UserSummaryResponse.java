package com.ecommerce.authservice.dto.response;

import com.ecommerce.authservice.entity.User;
import com.ecommerce.authservice.entity.UserStatus;

import java.time.Instant;
import java.util.List;

public record UserSummaryResponse(
        Long id,
        String email,
        String phoneNumber,
        UserStatus status,
        List<String> roles,
        Instant createdAt
) {
    public static UserSummaryResponse from(User user) {
        List<String> roleNames = user.getRoles().stream()
                .map(role -> role.getName().name())
                .sorted()
                .toList();

        return new UserSummaryResponse(
                user.getId(),
                user.getEmail(),
                user.getPhoneNumber(),
                user.getStatus(),
                roleNames,
                user.getCreatedAt()
        );
    }
}