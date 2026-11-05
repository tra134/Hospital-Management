package com.Hospital.api.modules.schedule.dto.response;

import com.Hospital.api.modules.schedule.dto.response.DoctorScheduleItemResponse;
import java.util.List;

public record DoctorScheduleListsResponse(
        List<DoctorScheduleItemResponse> allSchedules,
        List<DoctorScheduleItemResponse> examinationSchedules,
        List<DoctorScheduleItemResponse> inpatientExaminationSchedules
) {
}