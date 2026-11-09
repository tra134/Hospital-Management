package com.Hospital.api.modules.schedule.dto.response;

import com.Hospital.api.modules.schedule.entity.DoctorSchedule;
import lombok.Builder;


@Builder
public record DoctorScheduleResponse(
        DoctorSchedule doctorSchedule,
        String doctorName,
        String roomName
) {
}
