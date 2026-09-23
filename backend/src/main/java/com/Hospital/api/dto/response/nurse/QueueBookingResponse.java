package com.Hospital.api.dto.response.nurse;

import lombok.Builder;

import java.util.UUID;

@Builder
public record QueueBookingResponse(
        UUID doctorScheduleId,
        int currentQueue,
        int maxQueue
) {
}
