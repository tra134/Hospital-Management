package com.Hospital.api.modules.examination.controller;

import com.Hospital.api.common.dto.GeneralResponse;
import com.Hospital.api.modules.examination.service.IMedicalExamServices;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController
@RequestMapping("/api/medical-records")
@PreAuthorize("hasRole('ROLE_USER')")
public class MedicalRecordController {
    private final IMedicalExamServices medicalExamServices;

    public MedicalRecordController(IMedicalExamServices medicalExamServices) {
        this.medicalExamServices = medicalExamServices;
    }

    @GetMapping
    public ResponseEntity<?> getMedicalRecords(
            @RequestHeader("Authorization") String authorization
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get medical records successfully",
                medicalExamServices.patientGetMedicalRecords(authorization)));
    }

    @GetMapping("/by-profile")
    public ResponseEntity<?> getMedicalRecordsByProfile(
            @RequestHeader("Authorization") String authorization,
            @RequestParam("patientProfileId") UUID patientProfileId,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "limit", defaultValue = "5") int limit
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get medical records successfully",
                medicalExamServices.patientGetMedicalRecordsByProfile(authorization, patientProfileId, page, limit)));
    }

    @GetMapping("/{medicalRecordId}")
    public ResponseEntity<?> getMedicalRecordDetails(
            @RequestHeader("Authorization") String authorization,
            @PathVariable("medicalRecordId") UUID medicalRecordId
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get medical record details successfully",
                medicalExamServices.patientGetMedicalRecordDetails(authorization, medicalRecordId)));
    }
}
