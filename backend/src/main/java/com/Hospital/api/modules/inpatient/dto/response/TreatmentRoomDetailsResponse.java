package com.Hospital.api.modules.inpatient.dto.response;

import com.Hospital.api.modules.organization.constant.RoomType;
import com.Hospital.api.modules.organization.entity.Room;

public record TreatmentRoomDetailsResponse(
        int roomId,
        String roomName,
        String roomDescription,
        int capacity,
        int beingUsed,
        RoomType roomType
) {
    public static TreatmentRoomDetailsResponse from(Room room) {
        return new TreatmentRoomDetailsResponse(
                room.getRoomId(),
                room.getRoomName(),
                room.getDescription(),
                room.getCapacity() != null ? room.getCapacity() : 0,
                room.getBeingUsed() != null ? room.getBeingUsed() : 0,
                room.getRoomType()
        );
    }
}