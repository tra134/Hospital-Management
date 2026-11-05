package com.Hospital.api.modules.payment.controller;

import com.Hospital.api.common.dto.GeneralResponse;
import com.Hospital.api.modules.payment.constant.PaymentType;
import com.Hospital.api.modules.payment.constant.TransactionStatus;
import com.Hospital.api.modules.payment.service.ITransactionServices;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/transactions")
@PreAuthorize("hasRole('ROLE_ADMIN')")
public class TransactionAdminController {
    private final ITransactionServices transactionServices;

    public TransactionAdminController(ITransactionServices transactionServices) {
        this.transactionServices = transactionServices;
    }

    @GetMapping("/filtered")
    public ResponseEntity<?> getAllTransactionsPagination(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int limit,
            @RequestParam(required = false) List<String> transactionPayment,
            @RequestParam(required = false) List<TransactionStatus> transactionStatus,
            @RequestParam(required = false) List<PaymentType> paymentTypes
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get filtered transactions successfully",
                transactionServices.getFilteredTransactionsPagination(page, limit, transactionPayment, transactionStatus, paymentTypes)));
    }

    @GetMapping("/{transactionId}")
    public ResponseEntity<?> getTransactionByIdAdmin(
            @PathVariable UUID transactionId
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get transaction successfully",
                transactionServices.getTransactionByIdAdmin(transactionId)));
    }
}
