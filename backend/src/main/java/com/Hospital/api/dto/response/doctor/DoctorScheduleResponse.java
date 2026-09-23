package com.Hospital.api.dto.response.doctor;

import com.Hospital.api.entity.DoctorSchedule;
import lombok.Builder;

import java.util.List;

@Builder
public record DoctorScheduleResponse(
        DoctorSchedule doctorSchedule,
        String doctorName,
        String roomName
) {
}
