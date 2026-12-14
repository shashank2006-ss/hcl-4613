package com.ecommerce.reviewservice.dto.response;

import com.ecommerce.reviewservice.entity.Review;

import java.time.Instant;

public record ReviewResponse(
        Long id,
        Long productId,
        Long customerId,
        Long orderItemId,
        int rating,
        String comment,
        Instant createdAt
) {
    public static ReviewResponse from(Review review) {
        return new ReviewResponse(
                review.getId(),
                review.getProductId(),
                review.getCustomerId(),
                review.getOrderItemId(),
                review.getRating(),
                review.getComment(),
                review.getCreatedAt()
        );
    }
}
