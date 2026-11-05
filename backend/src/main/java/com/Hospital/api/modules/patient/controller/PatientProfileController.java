package com.Hospital.api.modules.patient.controller;

import com.Hospital.api.common.dto.GeneralResponse;
import com.Hospital.api.modules.patient.dto.request.AddPatientProfileRequest;
import com.Hospital.api.modules.patient.dto.request.CreatePatientProfileRequest;
import com.Hospital.api.modules.patient.dto.request.FindPatientCodeRequest;
import com.Hospital.api.modules.patient.dto.request.SendOTPPatientProfileRequest;
import com.Hospital.api.modules.patient.service.IPatientProfileServices;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController
@RequestMapping("/api/patients/patient-profiles")
@PreAuthorize("hasRole('ROLE_USER')")
public class PatientProfileController {
    private final IPatientProfileServices patientProfileServices;

    public PatientProfileController(IPatientProfileServices patientProfileServices) {
        this.patientProfileServices = patientProfileServices;
    }

    @PostMapping
    public ResponseEntity<?> createPatientProfile(
            @RequestHeader("Authorization") String authorization,
            @RequestBody @Valid CreatePatientProfileRequest request
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Create patient profile successfully",
                patientProfileServices.createPatientProfile(authorization, request)));
    }

    @GetMapping
    public ResponseEntity<?> getActivePatientProfile(
            @RequestHeader("Authorization") String authorization
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get active patient profile successfully",
                patientProfileServices.getActivePatientProfile(authorization)));
    }

    @DeleteMapping("/{patientProfileId}")
    public ResponseEntity<?> deletePatientProfile(
            @RequestHeader("Authorization") String authorization,
            @PathVariable("patientProfileId") UUID patientProfileId
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Delete patient profile successfully",
                patientProfileServices.deletePatientProfile(authorization, patientProfileId)));
    }

    @PutMapping("/{patientProfileId}")
    public ResponseEntity<?> updatePatientProfile(
            @RequestHeader("Authorization") String authorization,
            @PathVariable("patientProfileId") UUID patientProfileId,
            @RequestBody @Valid CreatePatientProfileRequest request
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Update patient profile successfully",
                patientProfileServices.updatePatientProfile(authorization, patientProfileId, request)));
    }

    @GetMapping("/search")
    public ResponseEntity<?> searchPatientProfileByPatientCode(
            @RequestParam(name = "patientCode") String patientCode
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Search Patient Profile Successful",
                patientProfileServices.patientSearchByPatientCode(patientCode)));
    }

    @PostMapping("/add-profile")
    public ResponseEntity<?> addPatientProfile(
            @RequestHeader("Authorization") String authorization,
            @RequestBody @Valid AddPatientProfileRequest request
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Add Patient Profile Successful",
                patientProfileServices.addPatientProfile(authorization, request)));
    }

    @PostMapping("/search-patient_code")
    public ResponseEntity<?> findPatientCode(
            @RequestBody @Valid FindPatientCodeRequest request
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Search Patient Profile Successful",
                patientProfileServices.findPatientCode(request)));
    }

    @PostMapping("/send-otp")
    public ResponseEntity<?> sendOTP(
            @RequestBody @Valid SendOTPPatientProfileRequest request
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Send OTP Successful",
                patientProfileServices.sendOTP(request)));
    }
}
