package com.Hospital.api.modules.rating.service;

import com.Hospital.api.modules.rating.dto.request.AddRatingRequest;
import com.Hospital.api.modules.rating.dto.response.RatingResponse;

import java.util.UUID;

public interface IRatingServices {

    RatingResponse addRating(String authorization, AddRatingRequest request);

    RatingResponse getRatingByBookingId(UUID bookingId);
}