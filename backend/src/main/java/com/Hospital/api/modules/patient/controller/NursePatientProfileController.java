package com.Hospital.api.modules.patient.controller;

import com.Hospital.api.common.dto.GeneralResponse;
import com.Hospital.api.modules.patient.dto.request.NurseCreatePatientProfileRequest;
import com.Hospital.api.modules.patient.dto.request.NurseUpdatePatientProfileRequest;
import com.Hospital.api.modules.patient.service.IPatientProfileServices;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Validated
@RestController
@RequestMapping("/api/nurse/patient-profiles")
@PreAuthorize("hasRole('NURSE') or hasRole('HEAD_NURSE')")
public class NursePatientProfileController {
    private final IPatientProfileServices patientProfileServices;

    public NursePatientProfileController(IPatientProfileServices patientProfileServices) {
        this.patientProfileServices = patientProfileServices;
    }

    @GetMapping
    public ResponseEntity<?> searchPatientProfiles(
            @RequestParam(name = "patientName") @NotBlank(message = "Patient name is required") String patientName,
            @RequestParam(name = "identityNumber", defaultValue = "") String identityNumber
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Search patient profiles successfully",
                patientProfileServices.searchPatientProfiles(patientName, identityNumber)));
    }

    @PutMapping
    public ResponseEntity<?> updatePatientProfile(
            @RequestBody @Valid NurseUpdatePatientProfileRequest request
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Update patient profile successfully",
                patientProfileServices.nurseUpdatePatientProfile(request)));
    }

    @PostMapping
    public ResponseEntity<?> createPatientProfile(
            @RequestBody @Valid NurseCreatePatientProfileRequest request
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Create patient profile successfully",
                patientProfileServices.nurseCreatePatientProfile(request)));
    }
}
