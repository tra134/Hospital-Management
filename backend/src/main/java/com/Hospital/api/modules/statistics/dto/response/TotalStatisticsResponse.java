package com.Hospital.api.modules.statistics.dto.response;

import java.util.List;

public record TotalStatisticsResponse(
        List<DepartmentStatisticsResponse> topDepartments,
        long totalPatients,
        long totalDepartments,
        List<PieChartItemResponse> paymentMethodStatistics
) {
}
