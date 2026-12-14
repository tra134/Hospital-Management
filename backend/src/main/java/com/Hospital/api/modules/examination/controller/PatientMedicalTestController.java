package com.Hospital.api.modules.examination.controller;

import com.Hospital.api.common.dto.GeneralResponse;
import com.Hospital.api.modules.examination.service.IMedicalTestServices;
import com.Hospital.api.modules.payment.dto.request.PayMedicalTestRequest;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/medical-tests")
@PreAuthorize("hasRole('ROLE_USER')")
public class PatientMedicalTestController {
    private final IMedicalTestServices medicalTestServices;

    public PatientMedicalTestController(IMedicalTestServices medicalTestServices) {
        this.medicalTestServices = medicalTestServices;
    }

    // The class is limited to patients; staff may also open a test, and the service checks ownership.
    @GetMapping("/{medicalTestCode}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> getMedicalTestDetails(
            @RequestHeader("Authorization") String authorization,
            @PathVariable("medicalTestCode") String medicalTestCode
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get medical test details successfully",
                medicalTestServices.patientGetMedicalTestDetails(authorization, medicalTestCode)));
    }

    @PostMapping("/payment")
    public ResponseEntity<?> payMedicalTest(
            @RequestHeader("Authorization") String authorization,
            @RequestBody @Valid PayMedicalTestRequest payMedicalTestRequest,
            HttpServletRequest request
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Pay medical test successfully",
                medicalTestServices.patientPayMedicalTest(authorization, payMedicalTestRequest, request.getHeader("origin"))));
    }

    @GetMapping
    public ResponseEntity<?> getMedicalTests(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "100") int limit
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get medical tests successfully",
                medicalTestServices.patientGetMedicalTests(page, limit)));
    }

    @GetMapping("/results/{patientCode}")
    public ResponseEntity<?> getMedicalTestResults(
            @RequestHeader("Authorization") String authorization,
            @PathVariable("patientCode") String patientCode,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(defaultValue = "DESC") String sort,
            @RequestParam int serviceId
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get medical test results successfully",
                medicalTestServices.patientGetMedicalTestResults(
                        authorization, patientCode, fromDate, toDate, sort, serviceId)));
    }
}
