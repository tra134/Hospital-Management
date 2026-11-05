package com.Hospital.api.modules.schedule.dto.response;

import com.Hospital.api.modules.schedule.entity.DoctorSchedule;
import lombok.Builder;

import java.util.List;

@Builder
public record DoctorScheduleResponse(
        DoctorSchedule doctorSchedule,
        String doctorName,
        String roomName
) {
}
