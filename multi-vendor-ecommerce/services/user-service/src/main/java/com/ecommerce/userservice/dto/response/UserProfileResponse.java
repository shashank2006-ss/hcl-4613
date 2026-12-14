package com.ecommerce.userservice.dto.response;

import com.ecommerce.userservice.entity.UserProfile;

import java.time.Instant;

public record UserProfileResponse(
        Long id,
        Long authUserId,
        String firstName,
        String lastName,
        String phone,
        Instant createdAt,
        Instant updatedAt
) {
    public static UserProfileResponse from(UserProfile profile) {
        return new UserProfileResponse(
                profile.getId(),
                profile.getAuthUserId(),
                profile.getFirstName(),
                profile.getLastName(),
                profile.getPhone(),
                profile.getCreatedAt(),
                profile.getUpdatedAt()
        );
    }
}