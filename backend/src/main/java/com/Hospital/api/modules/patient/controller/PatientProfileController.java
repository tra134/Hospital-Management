package com.Hospital.api.modules.patient.controller;

import com.Hospital.api.common.dto.GeneralResponse;
import com.Hospital.api.modules.patient.dto.request.AddPatientProfileRequest;
import com.Hospital.api.modules.patient.dto.request.CreatePatientProfileRequest;
import com.Hospital.api.modules.patient.dto.request.FindPatientCodeRequest;
import com.Hospital.api.modules.patient.dto.request.SendOTPPatientProfileRequest;
import com.Hospital.api.modules.patient.service.IPatientProfileServices;
import com.Hospital.api.common.exception.StatusCodeException;
import com.Hospital.api.common.util.FixedWindowRateLimiter;
import com.Hospital.api.security.CustomUserDetails;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController
@RequestMapping("/api/patients/patient-profiles")
@PreAuthorize("hasRole('ROLE_USER')")
public class PatientProfileController {
    private final IPatientProfileServices patientProfileServices;
    // These lookups let a signed-in user probe other people's profiles, so each account gets few calls.
    private final FixedWindowRateLimiter lookupLimiter;

    public PatientProfileController(
            IPatientProfileServices patientProfileServices,
            @Value("${app.rate-limit.profile-lookup-per-minute:10}") int lookupsPerMinute
    ) {
        this.patientProfileServices = patientProfileServices;
        this.lookupLimiter = new FixedWindowRateLimiter(lookupsPerMinute, 60_000);
    }

    private void limitLookups(CustomUserDetails principal) {
        if (!lookupLimiter.tryAcquire(principal.getUsername())) {
            throw new StatusCodeException("Too many requests, please try again later", 429);
        }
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
            @AuthenticationPrincipal CustomUserDetails principal,
            @RequestParam(name = "patientCode") String patientCode
    ) {
        limitLookups(principal);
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
            @AuthenticationPrincipal CustomUserDetails principal,
            @RequestBody @Valid FindPatientCodeRequest request
    ) {
        limitLookups(principal);
        return ResponseEntity.ok(GeneralResponse.ok(
                "Search Patient Profile Successful",
                patientProfileServices.findPatientCode(request)));
    }

    @PostMapping("/send-otp")
    public ResponseEntity<?> sendOTP(
            @AuthenticationPrincipal CustomUserDetails principal,
            @RequestBody @Valid SendOTPPatientProfileRequest request
    ) {
        limitLookups(principal);
        return ResponseEntity.ok(GeneralResponse.ok(
                "Send OTP Successful",
                patientProfileServices.sendOTP(request)));
    }
}
