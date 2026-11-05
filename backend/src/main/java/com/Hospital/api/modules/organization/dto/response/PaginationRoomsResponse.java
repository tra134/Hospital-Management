package com.Hospital.api.modules.organization.dto.response;

import java.util.List;

public record PaginationRoomsResponse(
        List<RoomResponse> rooms,
        long total,
        int page,
        int limit,
        boolean hasExaminationRooms
) {
}