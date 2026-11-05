package com.Hospital.api.modules.inpatient.dto.response;

import com.Hospital.api.modules.organization.constant.RoomType;

public record RoomStatisticResponse(
        RoomType roomType,
        long totalRooms,
        long totalBed,
        long totalBedUsed
) {
}