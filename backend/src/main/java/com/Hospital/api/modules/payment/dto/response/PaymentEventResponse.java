package com.Hospital.api.modules.payment.dto.response;

import com.Hospital.api.modules.payment.entity.PaymentEvent;

import java.time.Instant;
import java.util.UUID;

/** A payment event for the admin list. The raw gateway payload is left out. */
public record PaymentEventResponse(
        UUID id,
        String provider,
        UUID transactionId,
        String orderId,
        String providerTransId,
        String amount,
        String resultCode,
        String message,
        String source,
        UUID refundOfEventId,
        String outcome,
        Instant createdAt
) {
    public static PaymentEventResponse from(PaymentEvent event) {
        return new PaymentEventResponse(event.getId(), event.getProvider(), event.getTransactionId(),
                event.getOrderId(), event.getProviderTransId(), event.getAmount(), event.getResultCode(),
                event.getMessage(), event.getSource(), event.getRefundOfEventId(), event.getOutcome(),
                event.getCreatedAt());
    }
}
