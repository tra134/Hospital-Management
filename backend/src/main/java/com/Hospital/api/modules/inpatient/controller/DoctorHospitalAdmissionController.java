package com.Hospital.api.modules.inpatient.controller;

import com.Hospital.api.common.dto.GeneralResponse;
import com.Hospital.api.modules.inpatient.constant.HospitalAdmissionState;
import com.Hospital.api.modules.inpatient.service.IHospitalAdmissionServices;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** The doctor's own inpatients, the entry point for asking a department transfer. */
@RestController
@RequestMapping("/api/doctor/hospital-admissions")
public class DoctorHospitalAdmissionController {
    private final IHospitalAdmissionServices hospitalAdmissionServices;

    public DoctorHospitalAdmissionController(IHospitalAdmissionServices hospitalAdmissionServices) {
        this.hospitalAdmissionServices = hospitalAdmissionServices;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('DOCTOR', 'HEAD_DOCTOR')")
    public ResponseEntity<?> getHospitalAdmissions(
            @RequestHeader("Authorization") String authorization,
            @RequestParam(name = "state", defaultValue = "BEING_TREATED") HospitalAdmissionState state,
            @RequestParam(name = "page", defaultValue = "1") int page,
            @RequestParam(name = "limit", defaultValue = "10") int limit
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get hospital admissions successfully",
                hospitalAdmissionServices.getDoctorHospitalAdmissions(authorization, state, page, limit)));
    }
}
