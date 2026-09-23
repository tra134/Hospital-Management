package com.Hospital.api.dto.response;

import com.Hospital.api.entity.Rating;

import java.util.Date;
import java.util.Optional;

public record RatingItemResponse(
        double rating,
        String review,
        Date ratedAt,
        String patientName
) {
    public static RatingItemResponse from(Rating rating) {
        return new RatingItemResponse(
                rating.getRatingPoint(),
                rating.getReview(),
                rating.getCreatedAt(),
                Optional.ofNullable(rating.getPatient())
                        .map(patient -> patient.getFullName())
                        .orElse(null)
        );
    }
}