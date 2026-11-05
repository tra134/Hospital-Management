package com.Hospital.api.modules.schedule.dto.response;

import com.Hospital.api.modules.schedule.dto.response.ScheduleRoomItemResponse;

public record ScheduleRoomHeadDoctorResponse(
        ScheduleRoomItemResponse morning,
        ScheduleRoomItemResponse afternoon,
        ScheduleRoomItemResponse evening,
        ScheduleRoomItemResponse night
) {
}
