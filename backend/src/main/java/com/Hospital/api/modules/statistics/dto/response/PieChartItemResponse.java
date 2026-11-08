package com.Hospital.api.modules.statistics.dto.response;

public record PieChartItemResponse(
        int id,
        long value,
        String label
) {
}
