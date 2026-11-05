package com.Hospital.api.modules.organization.dto.response;

import com.Hospital.api.modules.organization.constant.RoomType;
import com.Hospital.api.modules.organization.entity.Room;

import java.util.Optional;

public record RoomResponse(
        int roomId,
        String roomName,
        String description,
        RoomType roomType,
        String departmentName,
        String medicalServiceName,
        int capacity,
        int beingUsed,
        boolean deleted
) {
    public static RoomResponse from(Room room) {
        return new RoomResponse(
                room.getRoomId(),
                room.getRoomName(),
                room.getDescription(),
                room.getRoomType(),
                Optional.ofNullable(room.getDepartment())
                        .map(department -> department.getDepartmentName())
                        .orElse(null),
                Optional.ofNullable(room.getMedicalService())
                        .map(service -> service.getServiceName())
                        .orElse(null),
                room.getCapacity() != null ? room.getCapacity() : 0,
                room.getBeingUsed() != null ? room.getBeingUsed() : 0,
                room.isDeleted()
        );
    }
}