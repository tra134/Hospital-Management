package com.Hospital.api.dto.response.admin;


import java.util.List;

public record FilteredDepartmentsResponse(
        List<DepartmentResponse> departments,
        int total,
        int page,
        int limit
) {
}