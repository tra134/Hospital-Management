package com.Hospital.api.modules.statistics.dto.response;

import java.util.List;

public record RevenueStatisticsResponse(
        List<Point> dataPoints
) {
    /** Amounts are in thousands. */
    public record Point(String label, double total, double booking, double test) {
    }
}
