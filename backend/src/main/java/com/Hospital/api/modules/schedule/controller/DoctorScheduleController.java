package com.Hospital.api.modules.schedule.controller;

import com.Hospital.api.common.dto.GeneralResponse;
import com.Hospital.api.modules.examination.constant.MedicalExamState;
import com.Hospital.api.modules.schedule.service.IScheduleDoctorServices;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController
@RequestMapping("/api/doctor/doctor-schedules")
@PreAuthorize("hasAnyRole('ROLE_DOCTOR', 'ROLE_HEAD_DOCTOR')")
public class DoctorScheduleController {
    private final IScheduleDoctorServices scheduleDoctorServices;

    public DoctorScheduleController(IScheduleDoctorServices scheduleDoctorServices) {
        this.scheduleDoctorServices = scheduleDoctorServices;
    }

    @GetMapping
    public ResponseEntity<?> getTodayDoctorSchedules(
            @RequestHeader("Authorization") String authorization
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Success",
                scheduleDoctorServices.getTodayDoctorSchedules(authorization)));
    }

    @GetMapping("/time-table")
    public ResponseEntity<?> getDoctorTimeTable(
            @RequestHeader("Authorization") String authorization
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Success",
                scheduleDoctorServices.getDoctorTimeTable(authorization)));
    }

    @GetMapping("/{doctorScheduleId}/medical-records")
    public ResponseEntity<?> searchMedicalExaminationRecord(
            @RequestHeader("Authorization") String authorization,
            @PathVariable("doctorScheduleId") UUID doctorScheduleId,
            @RequestParam(value = "patientName", defaultValue = "") String patientName,
            @RequestParam(value = "state") MedicalExamState state,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "5") int size
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Success",
                scheduleDoctorServices.searchMedicalExaminationRecord(authorization, doctorScheduleId, patientName, state, page, size)));
    }

    @GetMapping("/{doctorScheduleId}/medical-records/count")
    public ResponseEntity<?> countMedicalExaminationRecord(
            @RequestHeader("Authorization") String authorization,
            @PathVariable("doctorScheduleId") UUID doctorScheduleId
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Success",
                scheduleDoctorServices.countMedicalExaminationRecord(authorization, doctorScheduleId)));
    }
}
