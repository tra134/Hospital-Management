package com.Hospital.api.modules.examination.controller;

import com.Hospital.api.common.dto.GeneralResponse;
import com.Hospital.api.modules.examination.dto.request.NonPatientMedicalExamRequest;
import com.Hospital.api.modules.examination.dto.request.PatientMedicalExamRequest;
import com.Hospital.api.modules.examination.service.IMedicalExamServices;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/nurse/medical-exams")
@PreAuthorize("hasRole('NURSE') or hasRole('HEAD_NURSE')")
public class NurseMedicalExamController {
    private final IMedicalExamServices medicalExamServices;

    public NurseMedicalExamController(IMedicalExamServices medicalExamServices) {
        this.medicalExamServices = medicalExamServices;
    }

    @PostMapping("/non-patient")
    public ResponseEntity<?> createNonPatientMedicalExamRecord(
            @RequestBody @Valid NonPatientMedicalExamRequest request
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Create medical examination record successfully",
                medicalExamServices.createNonPatientMedicalExamRecord(request)));
    }

    @PostMapping("/patient")
    public ResponseEntity<?> createPatientMedicalExamRecord(
            @RequestBody @Valid PatientMedicalExamRequest request
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Create medical examination record successfully",
                medicalExamServices.createPatientMedicalExamRecord(request)));
    }
}
