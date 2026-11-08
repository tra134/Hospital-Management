package com.Hospital.api.modules.statistics.dto.response;

public record HomeStatisticsResponse(
        long totalDoctors,
        long totalDepartments
) {
}
