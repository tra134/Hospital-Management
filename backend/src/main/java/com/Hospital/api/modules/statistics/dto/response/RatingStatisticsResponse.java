package com.Hospital.api.modules.statistics.dto.response;

import com.Hospital.api.modules.rating.dto.response.RatingItemResponse;

import java.util.List;
import java.util.Map;

public record RatingStatisticsResponse(
        List<RatingItemResponse> ratings,
        long totalRatings,
        double ratingPoint,
        Map<Integer, Long> ratingStatistics
) {
}