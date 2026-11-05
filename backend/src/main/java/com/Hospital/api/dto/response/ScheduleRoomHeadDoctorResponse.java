package com.Hospital.api.dto.response;

import com.Hospital.api.dto.response.doctor.ScheduleRoomItemResponse;

public record ScheduleRoomHeadDoctorResponse(
        ScheduleRoomItemResponse morning,
        ScheduleRoomItemResponse afternoon,
        ScheduleRoomItemResponse evening,
        ScheduleRoomItemResponse night
) {
}
