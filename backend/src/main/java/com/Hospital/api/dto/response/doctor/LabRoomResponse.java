package com.Hospital.api.dto.response.doctor;

import com.Hospital.api.constant.RoomType;
import com.Hospital.api.entity.Room;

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