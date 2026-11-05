package com.Hospital.api.modules.payment.controller;

import com.Hospital.api.common.dto.GeneralResponse;
import com.Hospital.api.modules.payment.service.ITransactionServices;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController
@RequestMapping("/api/transactions")
@PreAuthorize("hasRole('ROLE_USER')")
public class TransactionController {
    private final ITransactionServices transactionServices;

    public TransactionController(ITransactionServices transactionServices) {
        this.transactionServices = transactionServices;
    }

    @GetMapping("/{transactionId}")
    public ResponseEntity<?> getTransactionById(
            @RequestHeader("Authorization") String authorization,
            @PathVariable("transactionId") UUID transactionId
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get transaction successfully",
                transactionServices.getTransactionById(authorization, transactionId)));
    }
}
