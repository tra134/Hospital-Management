package com.Hospital.api.modules.examination.controller;

import com.Hospital.api.common.dto.GeneralResponse;
import com.Hospital.api.modules.examination.dto.request.CreateMedicalTestRequest;
import com.Hospital.api.modules.examination.dto.request.UpdateMedicalRecordRequest;
import com.Hospital.api.modules.examination.service.IMedicalExamServices;
import com.Hospital.api.modules.inpatient.dto.request.HospitalAdmissionRequest;
import com.Hospital.api.modules.pharmacy.dto.request.AddMedicineRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController
@RequestMapping("/api/doctor/medical-records")
@PreAuthorize("hasAnyRole('ROLE_DOCTOR', 'ROLE_HEAD_DOCTOR')")
public class MedicalExamController {
    private final IMedicalExamServices medicalExamServices;

    public MedicalExamController(IMedicalExamServices medicalExamServices) {
        this.medicalExamServices = medicalExamServices;
    }

    @PutMapping("/{medicalExaminationId}/accept/{doctorScheduleId}")
    public ResponseEntity<?> acceptMedicalExamination(
            @RequestHeader("Authorization") String authorization,
            @PathVariable("medicalExaminationId") UUID medicalExaminationId,
            @PathVariable("doctorScheduleId") UUID doctorScheduleId
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Accept medical examination successfully",
                medicalExamServices.acceptMedicalExamination(authorization, medicalExaminationId, doctorScheduleId)));
    }

    @PutMapping("/{medicalExaminationId}/complete")
    public ResponseEntity<?> completeMedicalExamination(
            @RequestHeader("Authorization") String authorization,
            @PathVariable("medicalExaminationId") UUID medicalExaminationId
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Complete medical examination successfully",
                medicalExamServices.completeMedicalExamination(authorization, medicalExaminationId)));
    }

    @GetMapping("/{medicalExaminationId}")
    public ResponseEntity<?> getMedicalExamination(
            @RequestHeader("Authorization") String authorization,
            @PathVariable("medicalExaminationId") UUID medicalExaminationId
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get medical examination successfully",
                medicalExamServices.doctorGetMedicalExamination(authorization, medicalExaminationId)));
    }

    @GetMapping("/{medicalExaminationId}/history/{historyId}")
    public ResponseEntity<?> getHistoryMedicalExamination(
            @RequestHeader("Authorization") String authorization,
            @PathVariable("medicalExaminationId") UUID medicalExaminationId,
            @PathVariable("historyId") UUID historyId
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get history medical examination successfully",
                medicalExamServices.doctorGetHistoryMedicalExamination(authorization, medicalExaminationId, historyId)));
    }

    @PutMapping("/{medicalExaminationId}")
    public ResponseEntity<?> updateMedicalExamination(
            @RequestHeader("Authorization") String authorization,
            @PathVariable("medicalExaminationId") UUID medicalExaminationId,
            @RequestBody @Valid UpdateMedicalRecordRequest request
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Update medical examination successfully",
                medicalExamServices.doctorUpdateMedicalRecord(authorization, medicalExaminationId, request)));
    }

    @PostMapping("/{medicalExaminationId}/medical-test")
    public ResponseEntity<?> createMedicalTest(
            @RequestHeader("Authorization") String authorization,
            @PathVariable("medicalExaminationId") UUID medicalExaminationId,
            @RequestBody @Valid CreateMedicalTestRequest request
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Create medical test successfully",
                medicalExamServices.doctorCreateMedicalTest(authorization, medicalExaminationId, request)));
    }

    @PostMapping("/{medicalExaminationId}/hospital-admission")
    public ResponseEntity<?> hospitalAdmission(
            @RequestHeader("Authorization") String authorization,
            @PathVariable("medicalExaminationId") UUID medicalExaminationId,
            @RequestBody @Valid HospitalAdmissionRequest request
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Create hospital admission successfully",
                medicalExamServices.doctorHospitalAdmission(authorization, medicalExaminationId, request)));
    }

    @GetMapping("/{medicalExaminationId}/medical-test")
    public ResponseEntity<?> getMedicalTests(
            @RequestHeader("Authorization") String authorization,
            @PathVariable("medicalExaminationId") UUID medicalExaminationId
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get medical tests successfully",
                medicalExamServices.doctorGetMedicalTests(authorization, medicalExaminationId)));
    }

    @DeleteMapping("/{medicalExaminationId}/medical-test/{medicalTestId}")
    public ResponseEntity<?> deleteMedicalTest(
            @RequestHeader("Authorization") String authorization,
            @PathVariable("medicalExaminationId") UUID medicalExaminationId,
            @PathVariable("medicalTestId") UUID medicalTestId
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Delete medical test successfully",
                medicalExamServices.doctorDeleteMedicalTest(authorization, medicalExaminationId, medicalTestId)));
    }

    @PostMapping("/{medicalExaminationId}/medicines")
    public ResponseEntity<?> addMedicine(
            @RequestHeader("Authorization") String authorization,
            @PathVariable("medicalExaminationId") UUID medicalExaminationId,
            @RequestBody @Valid AddMedicineRequest request
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Add medicine successfully",
                medicalExamServices.doctorAddMedicine(authorization, medicalExaminationId, request)));
    }

    @GetMapping("/{medicalExaminationId}/medicines")
    public ResponseEntity<?> getMedicines(
            @RequestHeader("Authorization") String authorization,
            @PathVariable("medicalExaminationId") UUID medicalExaminationId
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get medicines successfully",
                medicalExamServices.doctorGetMedicines(authorization, medicalExaminationId)));
    }

    @DeleteMapping("/{medicalExaminationId}/medicines/{prescriptionItemId}")
    public ResponseEntity<?> deleteMedicine(
            @RequestHeader("Authorization") String authorization,
            @PathVariable("medicalExaminationId") UUID medicalExaminationId,
            @PathVariable("prescriptionItemId") UUID prescriptionItemId
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Delete medicine successfully",
                medicalExamServices.doctorDeleteMedicine(authorization, medicalExaminationId, prescriptionItemId)));
    }
}
