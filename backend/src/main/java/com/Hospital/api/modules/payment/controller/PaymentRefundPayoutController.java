package com.Hospital.api.modules.payment.controller;

import com.Hospital.api.common.dto.GeneralResponse;
import com.Hospital.api.modules.payment.service.IPaymentRefundServices;
import com.Hospital.api.security.CustomUserDetails;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** Cash refunds that could not go to a wallet: the cashier or an admin records the payout. */
@RestController
@RequestMapping("/api/payments/refunds")
public class PaymentRefundPayoutController {
    private final IPaymentRefundServices refundServices;

    public PaymentRefundPayoutController(IPaymentRefundServices refundServices) {
        this.refundServices = refundServices;
    }

    @PostMapping("/{transactionId}/paid")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_CASHIER')")
    public ResponseEntity<?> markPaid(
            @PathVariable UUID transactionId,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Manual refund marked as paid",
                refundServices.markManualRefundPaid(transactionId, principal.getUsername())));
    }
}
