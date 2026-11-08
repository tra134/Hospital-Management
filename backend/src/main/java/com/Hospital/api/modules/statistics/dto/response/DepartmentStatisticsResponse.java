package com.Hospital.api.modules.statistics.dto.response;

import com.Hospital.api.modules.organization.entity.Department;
import com.Hospital.api.modules.staff.entity.Doctor;

import java.util.UUID;

public record DepartmentStatisticsResponse(
        int departmentId,
        String departmentName,
        UUID headDoctorId,
        String headDoctorName,
        long totalBookings
) {
    public static DepartmentStatisticsResponse from(Department department,
                                                    long totalBookings) {
        Doctor headDoctor = department.getHeadDoctor();

        return new DepartmentStatisticsResponse(
                department.getDepartmentId(),
                department.getDepartmentName(),
                headDoctor != null ? headDoctor.getStaffId() : null,
                headDoctor != null ? headDoctor.getFullName() : null,
                totalBookings
        );
    }
}