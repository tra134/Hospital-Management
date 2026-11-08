package com.Hospital.api.modules.statistics.dto.response;

import com.Hospital.api.modules.staff.constant.Degree;
import com.Hospital.api.modules.staff.entity.Doctor;

import java.util.UUID;

public record DoctorItemStatisticsResponse(
        UUID doctorId,
        String doctorName,
        String avatar,
        Degree degree,
        boolean headDoctor,
        double rating,
        int totalRatings,
        long totalBookings
) {
    public static DoctorItemStatisticsResponse from(Doctor doctor, long totalBookings) {
        return new DoctorItemStatisticsResponse(
                doctor.getStaffId(),
                doctor.getFullName(),
                doctor.getAvatar(),
                doctor.getDegree(),
                doctor.isHeadOfDepartment(),
                doctor.getRating(),
                doctor.getRatings().size(),
                totalBookings
        );
    }
}
