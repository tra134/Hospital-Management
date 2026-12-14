package com.Hospital.api.modules.staff.controller;

import com.Hospital.api.common.dto.GeneralResponse;
import com.Hospital.api.modules.staff.service.IDoctorServices;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/doctors")
@PreAuthorize("hasRole('ROLE_ADMIN')")
public class DoctorAdminController {
    private final IDoctorServices doctorServices;

    public DoctorAdminController(IDoctorServices doctorServices) {
        this.doctorServices = doctorServices;
    }

    @DeleteMapping("/{staffId}/head-doctor")
    public ResponseEntity<?> deleteHeadDoctor(
            @PathVariable UUID staffId
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Head Doctor deleted successfully",
                doctorServices.deleteHeadDoctor(staffId)));
    }

    @GetMapping("/not-in-department")
    public ResponseEntity<?> getDoctorsNotInDepartment() {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get all doctor not in department successfully",
                doctorServices.getDoctorNotInDepartment()));
    }

    @GetMapping("/patient-statistics")
    public ResponseEntity<?> getPatientStatistics(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam UUID staffId
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get patient statistics successfully",
                doctorServices.getPatientStatistics(startDate, endDate, staffId)));
    }

    @GetMapping("/{staffId}/reviews")
    public ResponseEntity<?> getReviews(
            @PathVariable UUID staffId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get reviews successfully",
                doctorServices.getReviews(staffId, page, limit)));
    }
}
