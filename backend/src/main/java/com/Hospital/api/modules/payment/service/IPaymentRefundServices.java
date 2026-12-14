package com.Hospital.api.modules.payment.service;

import com.Hospital.api.modules.payment.entity.PaymentEvent;

import java.util.List;
import java.util.UUID;

public interface IPaymentRefundServices {
    /** Refunds, through MoMo, every late payment recorded for this transaction. Returns the refund events. */
    List<PaymentEvent> refundTransaction(UUID transactionId);

    /** Refunds late MoMo payments that still need it (used by the optional job). Returns how many succeeded. */
    int refundPendingLatePayments();
}
