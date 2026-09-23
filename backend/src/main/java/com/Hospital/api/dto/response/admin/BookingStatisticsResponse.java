package com.Hospital.api.dto.response.admin;

import java.util.List;

public record BookingStatisticsResponse(
        List<DataPoint> dataPoints
) {
    public record DataPoint(String label, long value) {
    }
}