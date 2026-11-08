package com.Hospital.api.modules.statistics.dto.response;

import com.Hospital.api.common.dto.DataPoint;

import java.util.List;

public record BookingStatisticsResponse(
        List<DataPoint> dataPoints
) {
}
