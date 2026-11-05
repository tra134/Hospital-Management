package com.Hospital.api.modules.inpatient.controller;

import com.Hospital.api.common.dto.GeneralResponse;
import com.Hospital.api.modules.examination.dto.request.CreateMedicalTestRequest;
import com.Hospital.api.modules.inpatient.dto.request.CreateTreatmentMedicineRequest;
import com.Hospital.api.modules.inpatient.dto.request.UpdateDailyHospitalAdmissionDetailsRequest;
import com.Hospital.api.modules.inpatient.dto.request.UpdateDischargeDetailsRequest;
import com.Hospital.api.modules.inpatient.service.IInpatientServices;
import com.Hospital.api.modules.pharmacy.dto.request.AddMedicineRequest;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping("/api/inpatient-nurse")
@PreAuthorize("hasRole('NURSE') or hasRole('HEAD_NURSE')")
public class InpatientNurseController {
    private final IInpatientServices inpatientServices;

    public InpatientNurseController(IInpatientServices inpatientServices) {
        this.inpatientServices = inpatientServices;
    }

    @GetMapping("/treatment-room")
    public ResponseEntity<?> getTreatmentRoomBySchedule(
            @RequestHeader("Authorization") String authorization
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get treatment room successfully",
                inpatientServices.getTreatmentRoomBySchedule(authorization)));
    }

    @GetMapping("/treatment-room/{roomId}/patients")
    public ResponseEntity<?> getPatientsByRoom(
            @RequestParam(value = "patientName", defaultValue = "") String patientName,
            @PathVariable("roomId") int roomId
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get patients successfully",
                inpatientServices.getPatientsByRoom(roomId, patientName)));
    }

    @PostMapping("/hospitalization/{hospitalizationId}/medical-tests")
    public ResponseEntity<?> createInpatientMedicalTest(
            @RequestHeader("Authorization") String authorization,
            @PathVariable("hospitalizationId") UUID hospitalizationId,
            @RequestBody @Valid CreateMedicalTestRequest request
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Create inpatient medical test successfully",
                inpatientServices.createInpatientMedicalTest(authorization, hospitalizationId, request)));
    }

    @GetMapping("/hospitalization/{hospitalizationId}/medical-tests")
    public ResponseEntity<?> getInpatientMedicalTests(
            @RequestHeader("Authorization") String authorization,
            @PathVariable("hospitalizationId") UUID hospitalizationId,
            @RequestParam(value = "serviceId", defaultValue = "0") int serviceId,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "5") int size
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get inpatient medical tests successfully",
                inpatientServices.getInpatientMedicalTests(authorization, hospitalizationId, serviceId, page, size)));
    }

    @DeleteMapping("/hospitalization/{hospitalizationId}/medical-tests/{medicalTestId}")
    public ResponseEntity<?> deleteInpatientMedicalTest(
            @RequestHeader("Authorization") String authorization,
            @PathVariable("hospitalizationId") UUID hospitalizationId,
            @PathVariable("medicalTestId") UUID medicalTestId
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Delete inpatient medical test successfully",
                inpatientServices.deleteInpatientMedicalTest(authorization, hospitalizationId, medicalTestId)));
    }

    @PostMapping("/hospitalization/{hospitalizationId}/details")
    public ResponseEntity<?> updateDailyHospitalAdmissionDetails(
            @RequestHeader("Authorization") String authorization,
            @PathVariable("hospitalizationId") UUID hospitalizationId,
            @RequestBody @Valid UpdateDailyHospitalAdmissionDetailsRequest request
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Update daily hospital admission details successfully",
                inpatientServices.convertHospitalizationDetailDTO(inpatientServices.updateDailyHospitalAdmissionDetails(authorization, hospitalizationId, request))));
    }

    @GetMapping("/hospitalization/{hospitalizationId}/details")
    public ResponseEntity<?> getDailyHospitalAdmissionDetails(
            @RequestHeader("Authorization") String authorization,
            @PathVariable("hospitalizationId") UUID hospitalizationId,
            @RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get daily hospital admission details successfully",
                inpatientServices.convertHospitalizationDetailDTO(inpatientServices.getDailyHospitalAdmissionDetails(authorization, hospitalizationId, date))));
    }

    @GetMapping("/hospitalization/{hospitalizationId}/medical-tests-by-date")
    public ResponseEntity<?> getInpatientMedicalTestsByDate(
            @RequestHeader("Authorization") String authorization,
            @PathVariable("hospitalizationId") UUID hospitalizationId,
            @RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get inpatient medical tests by date successfully",
                inpatientServices.getInpatientMedicalTestsByDate(authorization, hospitalizationId, date)));
    }

    @GetMapping("/hospitalization/{hospitalizationId}/medicines")
    public ResponseEntity<?> getMedicinesOfHospitalAdmission(
            @RequestHeader("Authorization") String authorization,
            @PathVariable("hospitalizationId") UUID hospitalizationId,
            @RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get medicines of hospital admission successfully",
                inpatientServices.getMedicinesOfHospitalAdmission(authorization, hospitalizationId, date)));
    }

    @PostMapping("/hospitalization/{hospitalizationId}/medicines")
    public ResponseEntity<?> createTreatmentMedicine(
            @RequestHeader("Authorization") String authorization,
            @PathVariable("hospitalizationId") UUID hospitalizationId,
            @RequestBody @Valid CreateTreatmentMedicineRequest request
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Create treatment medicine successfully",
                inpatientServices.createTreatmentMedicine(authorization, hospitalizationId, request)));
    }

    @DeleteMapping("/hospitalization/{hospitalizationId}/medicines/{treatmentMedicineId}")
    public ResponseEntity<?> deleteTreatmentMedicine(
            @RequestHeader("Authorization") String authorization,
            @PathVariable("hospitalizationId") UUID hospitalizationId,
            @PathVariable("treatmentMedicineId") UUID treatmentMedicineId,
            @RequestParam(value = "tomorrow", defaultValue = "false") boolean deleteFromTomorrow
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Delete treatment medicine successfully",
                inpatientServices.deleteTreatmentMedicine(authorization, hospitalizationId, treatmentMedicineId, deleteFromTomorrow)));
    }

    @GetMapping("/hospitalization/{hospitalizationId}/general-info")
    public ResponseEntity<?> getGeneralInfoOfHospitalAdmission(
            @RequestHeader("Authorization") String authorization,
            @PathVariable("hospitalizationId") UUID hospitalizationId
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get general info successfully",
                inpatientServices.getGeneralInfoOfHospitalAdmission(authorization, hospitalizationId)));
    }

    @GetMapping("/hospitalization/{hospitalizationId}/invoices")
    public ResponseEntity<?> getInvoicesOfHospitalAdmission(
            @RequestHeader("Authorization") String authorization,
            @PathVariable("hospitalizationId") UUID hospitalizationId
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get invoices of hospital admission successfully",
                inpatientServices.getInvoicesOfHospitalAdmission(authorization, hospitalizationId)));
    }

    @GetMapping("/hospitalization/{hospitalizationId}/discharge")
    public ResponseEntity<?> getDischargeDetails(
            @RequestHeader("Authorization") String authorization,
            @PathVariable("hospitalizationId") UUID hospitalizationId
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get discharge details successfully",
                inpatientServices.getDischargeDetails(authorization, hospitalizationId)));
    }

    @PutMapping("/hospitalization/{hospitalizationId}/discharge")
    public ResponseEntity<?> updateDischargeDetails(
            @RequestHeader("Authorization") String authorization,
            @PathVariable("hospitalizationId") UUID hospitalizationId,
            @RequestBody @Valid UpdateDischargeDetailsRequest request
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Update discharge details successfully",
                inpatientServices.updateDischargeDetails(authorization, hospitalizationId, request)));
    }

    @GetMapping("/hospitalization/{hospitalizationId}/discharge-confirm")
    public ResponseEntity<?> confirmDischarge(
            @RequestHeader("Authorization") String authorization,
            @PathVariable("hospitalizationId") UUID hospitalizationId
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Confirm discharge successfully",
                inpatientServices.confirmDischarge(authorization, hospitalizationId)));
    }

    @PostMapping("/hospitalization/{hospitalizationId}/discharge-medicines")
    public ResponseEntity<?> addDischargeMedicines(
            @RequestHeader("Authorization") String authorization,
            @PathVariable("hospitalizationId") UUID hospitalizationId,
            @RequestBody @Valid AddMedicineRequest request
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Add discharge medicine successfully",
                inpatientServices.addDischargeMedicines(authorization, hospitalizationId, request)));
    }

    @GetMapping("/hospitalization/{hospitalizationId}/discharge-medicines")
    public ResponseEntity<?> getDischargeMedicines(
            @RequestHeader("Authorization") String authorization,
            @PathVariable("hospitalizationId") UUID hospitalizationId
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get discharge medicines successfully",
                inpatientServices.getDischargeMedicines(authorization, hospitalizationId)));
    }

    @DeleteMapping("/hospitalization/{hospitalizationId}/discharge-medicines/{prescriptionItemId}")
    public ResponseEntity<?> deleteDischargeMedicine(
            @RequestHeader("Authorization") String authorization,
            @PathVariable("hospitalizationId") UUID hospitalizationId,
            @PathVariable("prescriptionItemId") UUID prescriptionItemId
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Delete discharge medicine successfully",
                inpatientServices.deleteDischargeMedicine(authorization, hospitalizationId, prescriptionItemId)));
    }

    @GetMapping("/medical-test-services")
    public ResponseEntity<?> getAllMedicalTestServices() {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get medical test services successfully",
                inpatientServices.getAllMedicalTestServices()));
    }

    @GetMapping("/doctors")
    public ResponseEntity<?> getAllDoctorInDepartment(
            @RequestHeader("Authorization") String authorization
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get doctors successfully",
                inpatientServices.getDoctorsInDepartment(authorization)));
    }
}
