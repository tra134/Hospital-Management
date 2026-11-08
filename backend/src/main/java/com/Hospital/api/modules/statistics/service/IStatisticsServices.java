package com.Hospital.api.modules.statistics.service;

import com.Hospital.api.modules.statistics.dto.response.BookingStatisticsResponse;
import com.Hospital.api.modules.statistics.dto.response.HomeStatisticsResponse;
import com.Hospital.api.modules.statistics.dto.response.RevenueStatisticsByDepartmentResponse;
import com.Hospital.api.modules.statistics.dto.response.RevenueStatisticsResponse;
import com.Hospital.api.modules.statistics.dto.response.TotalStatisticsByDepartmentResponse;
import com.Hospital.api.modules.statistics.dto.response.TotalStatisticsResponse;

import java.time.LocalDate;

public interface IStatisticsServices {

    TotalStatisticsResponse getStatistics();

    TotalStatisticsByDepartmentResponse getStatisticsByDepartment(int departmentId);

    RevenueStatisticsResponse getRevenueStatistics(LocalDate startDate, LocalDate endDate);

    RevenueStatisticsByDepartmentResponse getRevenueStatisticsByDepartment(
            int departmentId,
            LocalDate startDate,
            LocalDate endDate
    );

    HomeStatisticsResponse getHomeStatistics();

    BookingStatisticsResponse getBookingStatistics(LocalDate startDate, LocalDate endDate);

    BookingStatisticsResponse getBookingStatisticsByDepartment(
            int departmentId,
            LocalDate startDate,
            LocalDate endDate
    );
}
