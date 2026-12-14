package com.Hospital.api.modules.payment.controller;

import com.Hospital.api.common.dto.GeneralResponse;
import com.Hospital.api.modules.payment.service.IPaymentRefundServices;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/admin/transactions")
@PreAuthorize("hasRole('ROLE_ADMIN')")
public class PaymentRefundAdminController {
    private final IPaymentRefundServices refundServices;

    public PaymentRefundAdminController(IPaymentRefundServices refundServices) {
        this.refundServices = refundServices;
    }

    /** Refunds, through MoMo, a payment that arrived after the transaction expired or failed. */
    @PostMapping("/{transactionId}/refund")
    public ResponseEntity<?> refund(@PathVariable UUID transactionId) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Refund requested",
                refundServices.refundTransaction(transactionId)));
    }
}
