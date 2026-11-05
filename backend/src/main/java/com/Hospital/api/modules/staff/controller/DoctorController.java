package com.Hospital.api.modules.staff.controller;

import com.Hospital.api.common.dto.GeneralResponse;
import com.Hospital.api.modules.staff.constant.Degree;
import com.Hospital.api.modules.staff.service.IDoctorServices;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/doctors")
public class DoctorController {
    private final IDoctorServices doctorServices;

    public DoctorController(IDoctorServices doctorServices) {
        this.doctorServices = doctorServices;
    }

    @GetMapping("/head-doctors")
    public ResponseEntity<?> getAllHeadDoctors() {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get all head doctors successfully",
                doctorServices.getAllHeadDoctors()));
    }

    @GetMapping
    public ResponseEntity<?> getMedicalExaminationDoctors(
            @RequestParam(name = "fullName", required = false, defaultValue = "") String fullName,
            @RequestParam(name = "departmentId", required = false) Integer departmentId,
            @RequestParam(name = "degree", required = false) Degree degree,
            @RequestParam(name = "page", required = false, defaultValue = "1") int page,
            @RequestParam(name = "limit", required = false, defaultValue = "10") int limit
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get all doctors successfully",
                doctorServices.getMedicalExaminationDoctors(fullName, departmentId, degree, page, limit)));
    }
}
