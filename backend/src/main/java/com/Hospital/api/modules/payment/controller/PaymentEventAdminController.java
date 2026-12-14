package com.Hospital.api.modules.payment.controller;

import com.Hospital.api.common.dto.GeneralResponse;
import com.Hospital.api.modules.payment.service.IPaymentRefundServices;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/payment-events")
@PreAuthorize("hasRole('ROLE_ADMIN')")
public class PaymentEventAdminController {
    private final IPaymentRefundServices refundServices;

    public PaymentEventAdminController(IPaymentRefundServices refundServices) {
        this.refundServices = refundServices;
    }

    /** Payment notifications and refunds, newest first; `outcome` keeps one outcome only. */
    @GetMapping
    public ResponseEntity<?> getPaymentEvents(
            @RequestParam(name = "outcome", required = false) String outcome,
            @RequestParam(name = "page", defaultValue = "1") int page,
            @RequestParam(name = "limit", defaultValue = "10") int limit
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get payment events successfully",
                refundServices.getPaymentEvents(outcome, page, limit)));
    }

    /** Late payments (MoMo and VNPay) that still wait for a refund. */
    @GetMapping("/late-payments")
    public ResponseEntity<?> getLatePayments(
            @RequestParam(name = "page", defaultValue = "1") int page,
            @RequestParam(name = "limit", defaultValue = "10") int limit
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get late payments successfully",
                refundServices.getLatePaymentsNeedingRefund(page, limit)));
    }
}
