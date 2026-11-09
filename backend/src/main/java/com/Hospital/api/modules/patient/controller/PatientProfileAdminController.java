package com.Hospital.api.modules.patient.controller;

import com.Hospital.api.common.dto.GeneralResponse;
import com.Hospital.api.modules.examination.service.IMedicalExamServices;
import com.Hospital.api.modules.patient.service.IPatientProfileServices;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/patient-profiles")
@PreAuthorize("hasRole('ROLE_ADMIN')")
public class PatientProfileAdminController {
    private final IPatientProfileServices patientProfileServices;

    private final IMedicalExamServices medicalExamServices;

    public PatientProfileAdminController(
            IPatientProfileServices patientProfileServices,
            IMedicalExamServices medicalExamServices) {
        this.patientProfileServices = patientProfileServices;
        this.medicalExamServices = medicalExamServices;
    }

    @GetMapping("/{patientProfileId}/medical-records")
    public ResponseEntity<?> getMedicalRecords(
            @PathVariable UUID patientProfileId
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get medical records successfully",
                medicalExamServices.getMedicalRecordsByPatientProfile(patientProfileId)));
    }

    @DeleteMapping("/{patientProfileId}")
    public ResponseEntity<?> deletePatientProfile(
            @PathVariable UUID patientProfileId
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Delete patient profile successfully",
                patientProfileServices.deletePatientProfileAdmin(patientProfileId)));
    }

    @PutMapping("/{patientProfileId}/restore")
    public ResponseEntity<?> restorePatientProfile(
            @PathVariable UUID patientProfileId
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Restore patient profile successfully",
                patientProfileServices.restorePatientProfileAdmin(patientProfileId)));
    }

    @GetMapping("/{patientProfileId}")
    public ResponseEntity<?> getPatientProfileById(
            @PathVariable UUID patientProfileId
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get patient profile successfully",
                patientProfileServices.getPatientProfileByIdAdmin(patientProfileId)));
    }
}
