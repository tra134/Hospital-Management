package com.Hospital.api.modules.rating.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record AddRatingRequest(
        @NotNull(message = "Rating is required")
        @Min(value = 1, message = "Rating must be at least 1")
        @Max(value = 5, message = "Rating must be at most 5")
        Integer rating,

        String review,

        @NotBlank(message = "Patient code is required")
        String patientCode,

        @NotNull(message = "Booking ID is required")
        UUID bookingId
) {
}