package com.Hospital.api.modules.pharmacy.controller;

import com.Hospital.api.common.dto.GeneralResponse;
import com.Hospital.api.modules.pharmacy.dto.request.MedicineReminderRequest;
import com.Hospital.api.modules.pharmacy.service.IMedicineReminderServices;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping("/api/medicine-reminders")
@PreAuthorize("hasRole('ROLE_USER')")
public class MedicineReminderController {
    private final IMedicineReminderServices medicineReminderServices;

    public MedicineReminderController(IMedicineReminderServices medicineReminderServices) {
        this.medicineReminderServices = medicineReminderServices;
    }

    @PostMapping
    public ResponseEntity<?> createMedicineReminder(
            @RequestHeader("Authorization") String authorization,
            @RequestBody @Valid MedicineReminderRequest medicineReminderRequest
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Create medicine reminder successfully",
                medicineReminderServices.patientCreateMedicineReminder(authorization, medicineReminderRequest)));
    }

    @PutMapping("/{reminderId}")
    public ResponseEntity<?> updateMedicineReminder(
            @PathVariable(name = "reminderId") UUID reminderId,
            @RequestHeader("Authorization") String authorization,
            @RequestBody @Valid MedicineReminderRequest medicineReminderRequest
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Update medicine reminder successfully",
                medicineReminderServices.patientUpdateMedicineReminder(
                        authorization, reminderId, medicineReminderRequest)));
    }

    @GetMapping
    public ResponseEntity<?> getMedicineReminders(
            @RequestHeader("Authorization") String authorization,
            @RequestParam(name = "date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get medicine reminders successfully",
                medicineReminderServices.patientGetMedicineReminders(authorization, date)));
    }

    // TODO: requires login here; TheDuckHospital allowed anonymous access from the notification tap.
    @GetMapping("/received")
    public ResponseEntity<?> confirmReceivedMedicineReminder(
            @RequestParam(name = "reminderId") UUID reminderId,
            @RequestParam(name = "confirmId") UUID confirmId
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Confirm received medicine reminder successfully",
                medicineReminderServices.confirmReceivedMedicineReminder(reminderId, confirmId)));
    }

    @GetMapping("/prescription")
    public ResponseEntity<?> searchPrescription(
            @RequestParam(name = "patientProfileId") UUID patientProfileId,
            @RequestParam(name = "startDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(name = "endDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestHeader(name = "Authorization") String authorization
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Search prescription successfully",
                medicineReminderServices.searchPrescription(authorization, patientProfileId, startDate, endDate)));
    }

    @GetMapping("/prescription-by-code")
    public ResponseEntity<?> searchPrescriptionByCode(
            @RequestParam(name = "patientProfileId") UUID patientProfileId,
            @RequestParam(name = "prescriptionCode") String prescriptionCode,
            @RequestHeader(name = "Authorization") String authorization
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Search prescription successfully",
                medicineReminderServices.searchPrescriptionByCode(authorization, patientProfileId, prescriptionCode)));
    }

    @GetMapping("/prescription/{prescriptionId}")
    public ResponseEntity<?> getPrescription(
            @PathVariable(name = "prescriptionId") UUID prescriptionId,
            @RequestHeader(name = "Authorization") String authorization,
            @RequestParam(name = "patientProfileId") UUID patientProfileId
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get prescription successfully",
                medicineReminderServices.getReminderPrescription(authorization, prescriptionId, patientProfileId)));
    }

    @DeleteMapping("/{reminderId}/{reminderDetailId}")
    public ResponseEntity<?> deleteMedicineReminderDetails(
            @PathVariable(name = "reminderId") UUID reminderId,
            @PathVariable(name = "reminderDetailId") UUID reminderDetailId,
            @RequestParam(name = "type") String type,
            @RequestHeader(name = "Authorization") String authorization
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Mark medicine as used successfully",
                medicineReminderServices.deleteMedicineReminderDetails(
                        authorization, reminderId, reminderDetailId, type)));
    }

    @DeleteMapping("/{reminderId}")
    public ResponseEntity<?> deleteMedicineReminder(
            @PathVariable(name = "reminderId") UUID reminderId,
            @RequestHeader(name = "Authorization") String authorization
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Delete medicine reminder successfully",
                medicineReminderServices.deleteMedicineReminder(authorization, reminderId)));
    }

    @GetMapping("/medicine-reminder-history")
    public ResponseEntity<?> getMedicineReminderHistory(
            @RequestHeader(name = "Authorization") String authorization
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get medicine reminder history successfully",
                medicineReminderServices.getMedicineReminderHistory(authorization)));
    }
}
