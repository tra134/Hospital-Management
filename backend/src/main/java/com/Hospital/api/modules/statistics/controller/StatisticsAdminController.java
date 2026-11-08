package com.Hospital.api.modules.statistics.controller;

import com.Hospital.api.common.dto.GeneralResponse;
import com.Hospital.api.modules.statistics.service.IStatisticsServices;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/admin/statistics")
@PreAuthorize("hasRole('ADMIN')")
public class StatisticsAdminController {

    private final IStatisticsServices statisticsServices;

    public StatisticsAdminController(IStatisticsServices statisticsServices) {
        this.statisticsServices = statisticsServices;
    }

    @GetMapping
    public ResponseEntity<?> getStatistics() {
        return ResponseEntity.ok(
                GeneralResponse.builder()
                        .success(true)
                        .message("Get statistics successfully")
                        .data(statisticsServices.getStatistics())
                        .build()
        );
    }

    @GetMapping("/{departmentId}")
    public ResponseEntity<?> getStatisticsByDepartment(@PathVariable int departmentId) {
        return ResponseEntity.ok(
                GeneralResponse.builder()
                        .success(true)
                        .message("Get statistics by department successfully")
                        .data(statisticsServices.getStatisticsByDepartment(departmentId))
                        .build()
        );
    }

    @GetMapping("/revenue")
    public ResponseEntity<?> getRevenueStatistics(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate
    ) {
        return ResponseEntity.ok(
                GeneralResponse.builder()
                        .success(true)
                        .message("Get revenue statistics successfully")
                        .data(statisticsServices.getRevenueStatistics(startDate, endDate))
                        .build()
        );
    }

    @GetMapping("/revenue/{departmentId}")
    public ResponseEntity<?> getRevenueStatisticsByDepartment(
            @PathVariable int departmentId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate
    ) {
        return ResponseEntity.ok(
                GeneralResponse.builder()
                        .success(true)
                        .message("Get revenue statistics by department successfully")
                        .data(statisticsServices.getRevenueStatisticsByDepartment(departmentId, startDate, endDate))
                        .build()
        );
    }

    @GetMapping("/booking")
    public ResponseEntity<?> getBookingStatistics(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate
    ) {
        return ResponseEntity.ok(
                GeneralResponse.builder()
                        .success(true)
                        .message("Get booking statistics successfully")
                        .data(statisticsServices.getBookingStatistics(startDate, endDate))
                        .build()
        );
    }

    @GetMapping("/booking/{departmentId}")
    public ResponseEntity<?> getBookingStatisticsByDepartment(
            @PathVariable int departmentId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate
    ) {
        return ResponseEntity.ok(
                GeneralResponse.builder()
                        .success(true)
                        .message("Get booking statistics by department successfully")
                        .data(statisticsServices.getBookingStatisticsByDepartment(departmentId, startDate, endDate))
                        .build()
        );
    }
}
