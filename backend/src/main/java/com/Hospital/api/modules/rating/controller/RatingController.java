package com.Hospital.api.modules.rating.controller;

import com.Hospital.api.modules.rating.dto.request.AddRatingRequest;
import com.Hospital.api.common.dto.GeneralResponse;
import com.Hospital.api.modules.rating.service.IRatingServices;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/rating")
public class RatingController {

    private final IRatingServices ratingServices;

    public RatingController(IRatingServices ratingServices) {
        this.ratingServices = ratingServices;
    }

    @PostMapping
    public ResponseEntity<?> addRating(
            @RequestHeader("Authorization") String authorization,
            @RequestBody @Valid AddRatingRequest request
    ) {
        return ResponseEntity.ok(
                GeneralResponse.builder()
                        .success(true)
                        .message("Rated successfully")
                        .data(ratingServices.addRating(authorization, request))
                        .build()
        );
    }

    @GetMapping("/{bookingId}")
    public ResponseEntity<?> getRatingByBookingId(@PathVariable("bookingId") UUID bookingId) {
        return ResponseEntity.ok(
                GeneralResponse.builder()
                        .success(true)
                        .message("Get rating successfully")
                        .data(ratingServices.getRatingByBookingId(bookingId))
                        .build()
        );
    }
}