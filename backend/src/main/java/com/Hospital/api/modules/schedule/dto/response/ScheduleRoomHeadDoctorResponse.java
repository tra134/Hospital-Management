package com.Hospital.api.modules.schedule.dto.response;

public record ScheduleRoomHeadDoctorResponse(
        ScheduleRoomItemResponse morning,
        ScheduleRoomItemResponse afternoon,
        ScheduleRoomItemResponse evening,
        ScheduleRoomItemResponse night
) {
}
