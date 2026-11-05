package com.Hospital.api.modules.payment.controller;

import com.Hospital.api.common.dto.GeneralResponse;
import com.Hospital.api.modules.payment.dto.request.CashierPaymentRequest;
import com.Hospital.api.modules.staff.service.ICashierServices;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cashiers/payments")
@PreAuthorize("hasAnyRole('ROLE_CASHIER')")
public class CashierPaymentController {
    private final ICashierServices cashierServices;

    public CashierPaymentController(ICashierServices cashierServices) {
        this.cashierServices = cashierServices;
    }

    @GetMapping("/{paymentCode}")
    public ResponseEntity<?> getPaymentDetails(
            @PathVariable String paymentCode
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get payment details successfully",
                cashierServices.getPaymentDetails(paymentCode)));
    }

    @PostMapping
    public ResponseEntity<?> createPayment(
            @RequestHeader("Authorization") String authorization,
            @RequestBody @Valid CashierPaymentRequest cashierPaymentRequest,
            @RequestHeader("origin") String origin
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Create payment successfully",
                cashierServices.createPayment(authorization, cashierPaymentRequest, origin)));
    }
}
