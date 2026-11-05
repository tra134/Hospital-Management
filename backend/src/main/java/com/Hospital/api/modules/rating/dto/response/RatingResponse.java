package com.Hospital.api.modules.rating.dto.response;

import com.Hospital.api.modules.booking.entity.Booking;
import com.Hospital.api.modules.rating.entity.Rating;

import java.time.Instant;

public record RatingResponse(
        boolean rated,
        double rating,
        String review,
        String reviewDisplay,
        Instant ratedAt
) {
    private static final String NOT_RATED_TEXT = "Chưa đánh giá";
    private static final String NO_REVIEW_TEXT = "Không có nhận xét";

    public static RatingResponse from(Booking booking) {
        Rating entityRating = booking.getRating();
        boolean rated = booking.isRated();

        String review = entityRating != null ? entityRating.getReview() : null;

        return new RatingResponse(
                rated,
                entityRating != null ? entityRating.getRatingPoint() : 0,
                review,
                resolveReviewDisplay(rated, review),
                entityRating != null ? entityRating.getCreatedAt() : null
        );
    }

    private static String resolveReviewDisplay(boolean rated,
                                               String review) {
        if (!rated) {
            return NOT_RATED_TEXT;
        }
        return (review == null || review.isBlank()) ? NO_REVIEW_TEXT : review;
    }
}