package com.Hospital.api.modules.statistics.dto.response;

import java.util.List;

public record BookingStatisticsResponse(
        List<DataPoint> dataPoints
) {
    public record DataPoint(String label, long value) {
    }
}