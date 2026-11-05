package com.Hospital.api.modules.organization.dto.response;

import com.Hospital.api.modules.organization.dto.response.RoomResponse;
import java.util.List;

public record FilteredRoomsResponse(
        List<RoomResponse> rooms,
        int total,
        int page,
        int limit
) {
}