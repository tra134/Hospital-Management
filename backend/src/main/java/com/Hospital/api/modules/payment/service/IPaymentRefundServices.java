package com.Hospital.api.modules.payment.service;

import com.Hospital.api.common.dto.PaginationResponse;
import com.Hospital.api.modules.payment.dto.response.PaymentEventResponse;
import com.Hospital.api.modules.payment.entity.PaymentEvent;

import java.util.List;
import java.util.UUID;

public interface IPaymentRefundServices {
    /** Refunds, through MoMo, every late payment recorded for this transaction. Returns the refund events. */
    List<PaymentEvent> refundTransaction(UUID transactionId);

    /** Refunds late MoMo payments that still need it (used by the optional job). Returns how many succeeded. */
    int refundPendingLatePayments();

    /**
     * The cashier handed the cash back for a refund that could not go to a wallet: marks that refund
     * transaction SUCCESS and records a payment event. Returns that event.
     */
    PaymentEventResponse markManualRefundPaid(UUID refundTransactionId, String paidBy);

    /** Payment events, newest first, optionally only one outcome. Page is 1-based. */
    PaginationResponse<PaymentEventResponse> getPaymentEvents(String outcome, int page, int limit);

    /** Late payments (any gateway) still waiting for a refund, newest first. */
    PaginationResponse<PaymentEventResponse> getLatePaymentsNeedingRefund(int page, int limit);
}
