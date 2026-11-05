package com.Hospital.api.modules.organization.dto.response;


import com.Hospital.api.modules.organization.dto.response.DepartmentResponse;
import java.util.List;

public record FilteredDepartmentsResponse(
        List<DepartmentResponse> departments,
        int total,
        int page,
        int limit
) {
}