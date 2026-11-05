package com.Hospital.api.modules.organization.dto.response;

import com.Hospital.api.modules.organization.dto.response.RoomResponse;

import java.util.List;

public record PaginationRoomsResponse(
        List<RoomResponse> rooms,
        long total,
        int page,
        int limit,
        boolean hasExaminationRooms
) {
}