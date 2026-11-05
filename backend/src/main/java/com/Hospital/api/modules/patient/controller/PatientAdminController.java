package com.Hospital.api.modules.patient.controller;

import com.Hospital.api.common.dto.GeneralResponse;
import com.Hospital.api.modules.patient.service.IPatientServices;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/patients")
@PreAuthorize("hasRole('ROLE_ADMIN')")
public class PatientAdminController {
    private final IPatientServices patientServices;

    public PatientAdminController(IPatientServices patientServices) {
        this.patientServices = patientServices;
    }

    @GetMapping("/filtered")
    public ResponseEntity<?> getFilteredPatientsPagination(
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int limit
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get filtered patients pagination successfully",
                patientServices.getPaginationFilteredPatients(search, page, limit)));
    }

    @GetMapping("/{patientId}")
    public ResponseEntity<?> getPatientById(
            @PathVariable UUID patientId
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get patient by id successfully",
                patientServices.getPatientById(patientId)));
    }
}
