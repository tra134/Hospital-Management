package com.Hospital.api.dto.response.doctor;

import lombok.Builder;

import java.util.List;
import java.util.Map;
import java.util.Date;

@Builder
public record DoctorScheduleListsResponse(
        List<DoctorScheduleResponse> todaySchedules,
        List<Date> dateHasSchedule
) {
}
