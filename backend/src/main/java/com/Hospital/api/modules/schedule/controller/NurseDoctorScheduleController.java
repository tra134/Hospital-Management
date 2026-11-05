package com.Hospital.api.modules.schedule.controller;

import com.Hospital.api.common.dto.GeneralResponse;
import com.Hospital.api.modules.schedule.service.IScheduleDoctorServices;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/nurse/doctor-schedules")
@PreAuthorize("hasRole('NURSE') or hasRole('HEAD_NURSE')")
public class NurseDoctorScheduleController {
    private final IScheduleDoctorServices scheduleDoctorServices;

    public NurseDoctorScheduleController(IScheduleDoctorServices scheduleDoctorServices) {
        this.scheduleDoctorServices = scheduleDoctorServices;
    }

    @GetMapping
    public ResponseEntity<?> getDoctorSchedules(
            @RequestParam(name = "departmentId", required = false) Integer departmentId
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get doctor schedules successfully",
                scheduleDoctorServices.getDoctorSchedulesByDepartmentId(departmentId)));
    }
}
