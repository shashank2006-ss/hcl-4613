package com.ecommerce.reviewservice.service;

import com.ecommerce.reviewservice.client.OrderClient;
import com.ecommerce.reviewservice.dto.request.CreateReviewRequest;
import com.ecommerce.reviewservice.dto.response.ProductReviewSummaryResponse;
import com.ecommerce.reviewservice.dto.response.ReviewResponse;
import com.ecommerce.reviewservice.entity.Review;
import com.ecommerce.reviewservice.exception.ApiException;
import com.ecommerce.reviewservice.repository.ReviewRepository;
import feign.FeignException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final OrderClient orderClient;

    public ReviewService(ReviewRepository reviewRepository, OrderClient orderClient) {
        this.reviewRepository = reviewRepository;
        this.orderClient = orderClient;
    }

    @Transactional
    public ReviewResponse createReview(Long customerId, CreateReviewRequest request) {
        if (reviewRepository.existsByOrderItemId(request.orderItemId())) {
            throw new ApiException(HttpStatus.CONFLICT, "A review already exists for order item " + request.orderItemId());
        }

        OrderClient.OrderItemVerificationDto verification = verifyEligibility(customerId, request.orderItemId());
        if (!verification.eligibleForReview()) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "Order item is not eligible for review (must belong to you and be DELIVERED)"
            );
        }

        Review review = new Review();
        review.setProductId(verification.productId());
        review.setCustomerId(customerId);
        review.setOrderItemId(request.orderItemId());
        review.setRating(request.rating());
        review.setComment(normalizeComment(request.comment()));

        try {
            return ReviewResponse.from(reviewRepository.save(review));
        } catch (DataIntegrityViolationException ex) {
            throw new ApiException(HttpStatus.CONFLICT, "A review already exists for order item " + request.orderItemId());
        }
    }

    @Transactional(readOnly = true)
    public Page<ReviewResponse> getProductReviews(Long productId, Pageable pageable) {
        return reviewRepository.findByProductIdOrderByCreatedAtDesc(productId, pageable)
                .map(ReviewResponse::from);
    }

    @Transactional(readOnly = true)
    public ProductReviewSummaryResponse getProductReviewSummary(Long productId) {
        long total = reviewRepository.countByProductId(productId);
        double avg = total == 0 ? 0.0 : Math.round(reviewRepository.findAverageRatingByProductId(productId) * 100.0) / 100.0;
        return new ProductReviewSummaryResponse(productId, avg, total);
    }

    private OrderClient.OrderItemVerificationDto verifyEligibility(Long customerId, Long orderItemId) {
        try {
            return orderClient.verifyOrderItem(orderItemId, customerId);
        } catch (FeignException.NotFound ex) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Order item not found: " + orderItemId);
        } catch (FeignException ex) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Unable to verify order item with order-service");
        }
    }

    private String normalizeComment(String comment) {
        if (comment == null || comment.isBlank()) {
            return null;
        }
        return comment.trim();
    }
}
