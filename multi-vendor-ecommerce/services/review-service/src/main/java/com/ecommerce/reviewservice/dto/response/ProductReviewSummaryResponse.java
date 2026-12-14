package com.ecommerce.reviewservice.dto.response;

public record ProductReviewSummaryResponse(
        Long productId,
        double averageRating,
        long totalReviews
) {
}
