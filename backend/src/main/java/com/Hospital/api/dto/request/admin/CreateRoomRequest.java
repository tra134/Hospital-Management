package com.Hospital.api.dto.request.admin;

import com.Hospital.api.constant.RoomType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CreateRoomRequest(
        @NotBlank(message = "Room name is required")
        String roomName,

        String description,

        @NotNull(message = "Department is required")
        Integer departmentId,

        @NotNull(message = "Room type is required")
        RoomType roomType,

        Integer medicalServiceId,

        @NotNull(message = "Capacity is required")
        @Positive(message = "Capacity must be greater than 0")
        Integer capacity
) {
}