package com.Hospital.api.modules.staff.controller;

import com.Hospital.api.common.dto.GeneralResponse;
import com.Hospital.api.modules.account.constant.Role;
import com.Hospital.api.modules.staff.dto.request.CreateStaffRequest;
import com.Hospital.api.modules.staff.dto.request.UpdateStaffRequest;
import com.Hospital.api.modules.staff.service.IStaffServices;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/staffs")
@PreAuthorize("hasRole('ROLE_ADMIN')")
public class StaffAdminController {
    private final IStaffServices staffServices;

    public StaffAdminController(IStaffServices staffServices) {
        this.staffServices = staffServices;
    }

    @PostMapping
    public ResponseEntity<?> createStaff(
            @ModelAttribute("data") @Valid CreateStaffRequest request
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Create staff successfully",
                staffServices.createStaff(request)));
    }

    @PutMapping("/{staffId}")
    public ResponseEntity<?> updateStaff(
            @PathVariable UUID staffId,
            @ModelAttribute("data") @Valid UpdateStaffRequest request
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Update staff successfully",
                staffServices.updateStaff(staffId, request)));
    }

    @GetMapping
    public ResponseEntity<?> getAllStaffs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "100") int limit
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get all staff successfully",
                staffServices.getAllStaffs(page, limit)));
    }

    @GetMapping("/filtered")
    public ResponseEntity<?> getFilteredStaffsPagination(
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int limit,
            @RequestParam(required = false) List<Role> staffRole,
            @RequestParam(defaultValue = "false, true") List<Boolean> staffStatus
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get filtered staffs pagination successfully",
                staffServices.getPaginationFilteredStaffs(search, page, limit, staffRole, staffStatus)));
    }

    @GetMapping("/{staffId}")
    public ResponseEntity<?> getStaffById(
            @PathVariable UUID staffId
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get staff by id successfully",
                staffServices.getStaffById(staffId)));
    }

    @DeleteMapping("/{staffId}")
    public ResponseEntity<?> deleteStaff(
            @PathVariable UUID staffId
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Delete staff successfully",
                staffServices.deleteStaff(staffId)));
    }

    @PutMapping("/{staffId}/restore")
    public ResponseEntity<?> restoreStaff(
            @PathVariable UUID staffId
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Restore staff successfully",
                staffServices.restoreStaff(staffId)));
    }
}
