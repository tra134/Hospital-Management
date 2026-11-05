package com.Hospital.api.dto.response.admin;

import com.Hospital.api.dto.response.admin.RoomResponse;
import java.util.List;

public record FilteredRoomsResponse(
        List<RoomResponse> rooms,
        int total,
        int page,
        int limit
) {
}