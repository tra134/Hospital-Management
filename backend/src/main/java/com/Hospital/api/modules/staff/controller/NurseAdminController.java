package com.Hospital.api.modules.staff.controller;

import com.Hospital.api.common.dto.GeneralResponse;
import com.Hospital.api.modules.staff.service.INurseServices;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/admin/nurses")
@PreAuthorize("hasRole('ADMIN')")
public class NurseAdminController {

    private final INurseServices nurseServices;

    public NurseAdminController(INurseServices nurseServices) {
        this.nurseServices = nurseServices;
    }

    @DeleteMapping("/{staffId}/head-nurse")
    public ResponseEntity<?> deleteHeadNurse(@PathVariable UUID staffId) {
        return ResponseEntity.ok(
                GeneralResponse.builder()
                        .success(true)
                        .message("Head Nurse deleted successfully")
                        .data(nurseServices.deleteHeadNurse(staffId))
                        .build()
        );
    }

    @GetMapping("/not-in-department")
    public ResponseEntity<?> getNursesNotInDepartment() {
        return ResponseEntity.ok(
                GeneralResponse.builder()
                        .success(true)
                        .message("Get all nurse not in department successfully")
                        .data(nurseServices.getNursesNotInDepartment())
                        .build()
        );
    }
}