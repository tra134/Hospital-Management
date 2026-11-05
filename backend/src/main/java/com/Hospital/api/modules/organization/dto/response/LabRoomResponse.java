package com.Hospital.api.modules.organization.dto.response;

import com.Hospital.api.modules.organization.constant.RoomType;
import com.Hospital.api.modules.organization.entity.Room;

public record LabRoomResponse(
        int roomId,
        String roomName,
        RoomType roomType,
        boolean deleted,
        String serviceName,
        int current,
        int total
) {
    public static LabRoomResponse from(Room room,
                                       int current,
                                       int total) {
        return new LabRoomResponse(
                room.getRoomId(),
                room.getRoomName(),
                room.getRoomType(),
                room.isDeleted(),
                room.getMedicalService() != null ? room.getMedicalService().getServiceName() : null,
                current,
                total
        );
    }
}