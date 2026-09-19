package com.Hospital.api.services;

import com.Hospital.api.dto.request.admin.AddRatingRequest;
import com.Hospital.api.dto.response.RatingResponse;

import java.util.UUID;

public interface IRatingServices {

    RatingResponse addRating(AddRatingRequest request);

    RatingResponse getRatingByBookingId(UUID bookingId);
}