package com.Hospital.api.modules.statistics.dto.response;

import java.util.List;

public record TotalStatisticsByDepartmentResponse(
        List<DoctorItemStatisticsResponse> topDoctors,
        long totalPatients,
        long totalDoctors,
        long totalNurses
) {
}
