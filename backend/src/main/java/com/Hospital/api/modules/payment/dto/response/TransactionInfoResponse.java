package com.Hospital.api.modules.payment.dto.response;

import com.Hospital.api.modules.payment.constant.PaymentType;
import com.Hospital.api.modules.payment.constant.TransactionStatus;
import com.Hospital.api.modules.payment.entity.Transaction;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record TransactionInfoResponse(
        UUID transactionId,
        BigDecimal amount,
        PaymentType paymentType,
        String paymentMethod,
        TransactionStatus status,
        Instant createdAt
) {
    public static TransactionInfoResponse from(Transaction transaction) {
        return new TransactionInfoResponse(
                transaction.getTransactionId(),
                transaction.getAmount(),
                transaction.getPaymentType(),
                transaction.getPaymentMethod(),
                transaction.getStatus(),
                transaction.getCreatedAt()
        );
    }
}
