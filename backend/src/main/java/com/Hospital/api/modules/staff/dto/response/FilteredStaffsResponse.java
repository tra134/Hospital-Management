package com.Hospital.api.modules.staff.dto.response;

import java.util.List;

public record FilteredStaffsResponse(
        List<StaffResponse> staffs,
        int total,
        int page,
        int limit
) {
}
