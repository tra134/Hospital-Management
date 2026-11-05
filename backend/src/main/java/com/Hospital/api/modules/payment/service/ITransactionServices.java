package com.Hospital.api.modules.payment.service;

import com.Hospital.api.modules.payment.constant.PaymentType;
import com.Hospital.api.modules.payment.constant.TransactionStatus;
import com.Hospital.api.modules.payment.dto.response.FilteredTransactionsResponse;
import com.Hospital.api.modules.payment.dto.response.TransactionInfoResponse;
import com.Hospital.api.modules.payment.dto.response.TransactionResponse;

import java.util.List;
import java.util.UUID;

public interface ITransactionServices {
    /** A transaction the caller made, or {@code null} when it does not belong to them. */
    TransactionInfoResponse getTransactionById(String token, UUID transactionId);

    FilteredTransactionsResponse getFilteredTransactionsPagination(
            int page,
            int limit,
            List<String> transactionPayment,
            List<TransactionStatus> transactionStatus,
            List<PaymentType> paymentTypes
    );

    TransactionResponse getTransactionByIdAdmin(UUID transactionId);
}
