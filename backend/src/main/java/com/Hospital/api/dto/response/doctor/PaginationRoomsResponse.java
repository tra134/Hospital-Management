package com.Hospital.api.dto.response.doctor;

import com.Hospital.api.dto.response.admin.RoomResponse;

import java.util.List;

public record PaginationRoomsResponse(
        List<RoomResponse> rooms,
        long total,
        int page,
        int limit,
        boolean hasExaminationRooms
) {
}