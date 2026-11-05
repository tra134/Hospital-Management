package com.Hospital.api.modules.schedule.controller;

import com.Hospital.api.common.dto.GeneralResponse;
import com.Hospital.api.modules.schedule.service.IScheduleDoctorServices;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController
@RequestMapping("/api/nurse/queue-number-schedules")
@PreAuthorize("hasRole('NURSE') or hasRole('HEAD_NURSE')")
public class NurseQueueNumberScheduleController {
    private final IScheduleDoctorServices scheduleDoctorServices;

    public NurseQueueNumberScheduleController(IScheduleDoctorServices scheduleDoctorServices) {
        this.scheduleDoctorServices = scheduleDoctorServices;
    }

    @PostMapping("/{doctorScheduleId}")
    public ResponseEntity<?> increaseQueueNumber(
            @PathVariable("doctorScheduleId") UUID doctorScheduleId
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Increase queue number successfully",
                scheduleDoctorServices.increaseQueueNumber(doctorScheduleId)));
    }

    @GetMapping("/{doctorScheduleId}")
    public ResponseEntity<?> getQueueNumber(
            @PathVariable("doctorScheduleId") UUID doctorScheduleId
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get queue number successfully",
                scheduleDoctorServices.getQueueNumber(doctorScheduleId)));
    }
}
