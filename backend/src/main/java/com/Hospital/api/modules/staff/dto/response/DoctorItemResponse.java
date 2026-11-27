package com.Hospital.api.modules.staff.dto.response;

import com.Hospital.api.modules.rating.dto.response.RatingItemResponse;
import com.Hospital.api.modules.staff.constant.Degree;
import com.Hospital.api.common.constant.Gender;
import com.Hospital.api.modules.schedule.dto.response.DoctorScheduleItemResponse;
import com.Hospital.api.modules.staff.entity.Doctor;
import com.Hospital.api.modules.schedule.entity.DoctorSchedule;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public record DoctorItemResponse(
        UUID doctorId,
        String doctorName,
        String avatar,
        Gender gender,
        Degree degree,
        String departmentName,
        List<DoctorScheduleItemResponse> doctorSchedules,
        double price,
        double rating,
        long totalRating,
        List<RatingItemResponse> ratings
) {
    public static DoctorItemResponse from(Doctor doctor,
                                          List<DoctorSchedule> doctorSchedules,
                                          double price,
                                          long totalRating,
                                          List<RatingItemResponse> ratings) {
        return new DoctorItemResponse(
                doctor.getStaffId(),
                doctor.getFullName(),
                doctor.getAvatar(),
                doctor.getGender(),
                doctor.getDegree(),
                Optional.ofNullable(doctor.getDepartment())
                        .map(department -> department.getDepartmentName())
                        .orElse(null),
                doctorSchedules.stream().map(DoctorScheduleItemResponse::from).toList(),
                price,
                doctor.getRating(),
                totalRating,
                ratings
        );
    }
}