package com.Hospital.api.dto.response.nurse;

import com.Hospital.api.modules.organization.constant.RoomType;

public record RoomStatisticResponse(
        RoomType roomType,
        long totalRooms,
        long totalBed,
        long totalBedUsed
) {
}