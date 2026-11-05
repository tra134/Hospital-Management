package com.Hospital.api.modules.staff.service;

import com.Hospital.api.modules.account.constant.Role;
import com.Hospital.api.modules.staff.dto.request.CreateStaffRequest;
import com.Hospital.api.modules.staff.dto.request.UpdateStaffRequest;
import com.Hospital.api.modules.staff.dto.response.FilteredStaffsResponse;
import com.Hospital.api.modules.staff.dto.response.StaffResponse;
import com.Hospital.api.modules.staff.entity.Staff;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface IStaffServices {
    /** Creates the staff member and a login account; returns the generated credentials. */
    Map<String, Object> createStaff(CreateStaffRequest request);

    void updateAvatar(UUID staffId, MultipartFile avatar);

    Staff updateStaff(UUID staffId, UpdateStaffRequest request);

    List<StaffResponse> getAllStaffs();

    boolean deleteStaff(UUID staffId);

    StaffResponse restoreStaff(UUID staffId);

    StaffResponse getStaffById(UUID staffId);

    FilteredStaffsResponse getPaginationFilteredStaffs(
            String search,
            int page,
            int limit,
            List<Role> staffRole,
            List<Boolean> staffStatus
    );
}
