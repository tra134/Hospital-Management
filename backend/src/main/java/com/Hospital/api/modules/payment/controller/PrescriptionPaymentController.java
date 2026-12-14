package com.Hospital.api.modules.payment.controller;

import com.Hospital.api.common.dto.GeneralResponse;
import com.Hospital.api.modules.payment.dto.request.PayMedicalTestRequest;
import com.Hospital.api.modules.payment.service.IPaymentServices;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/prescriptions")
@PreAuthorize("hasRole('ROLE_USER')")
public class PrescriptionPaymentController {
    private final IPaymentServices paymentServices;

    public PrescriptionPaymentController(IPaymentServices paymentServices) {
        this.paymentServices = paymentServices;
    }

    /** Pays the medicine fee of an outpatient prescription; referenceCode is the prescription code. */
    @PostMapping("/payment")
    public ResponseEntity<?> payPrescription(
            @RequestHeader("Authorization") String authorization,
            @RequestBody @Valid PayMedicalTestRequest payRequest,
            HttpServletRequest request
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Pay prescription successfully",
                paymentServices.patientPayPrescription(authorization, payRequest, request.getHeader("origin"))));
    }
}
