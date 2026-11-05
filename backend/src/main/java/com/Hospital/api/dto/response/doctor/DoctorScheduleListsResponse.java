package com.Hospital.api.dto.response.doctor;

import com.Hospital.api.dto.response.doctor.DoctorScheduleItemResponse;
import java.util.List;

public record DoctorScheduleListsResponse(
        List<DoctorScheduleItemResponse> allSchedules,
        List<DoctorScheduleItemResponse> examinationSchedules,
        List<DoctorScheduleItemResponse> inpatientExaminationSchedules
) {
}