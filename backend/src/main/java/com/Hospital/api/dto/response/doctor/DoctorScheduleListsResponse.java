package com.Hospital.api.dto.response.doctor;

import java.util.List;

public record DoctorScheduleListsResponse(
        List<DoctorScheduleItemResponse> allSchedules,
        List<DoctorScheduleItemResponse> examinationSchedules,
        List<DoctorScheduleItemResponse> inpatientExaminationSchedules
) {
}