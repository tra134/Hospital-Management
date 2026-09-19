package com.Hospital.api.dto.response.admin;

import java.util.List;

public record FilteredRoomsResponse(
        List<RoomResponse> rooms,
        int total,
        int page,
        int limit
) {
}