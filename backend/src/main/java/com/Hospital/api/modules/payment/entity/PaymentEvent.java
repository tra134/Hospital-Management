package com.Hospital.api.modules.payment.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

/** One MoMo or VNPay payment notification as received, with how it was handled. */
@Entity
@Table(name = "payment_events")
@Getter
@Setter
@NoArgsConstructor
public class PaymentEvent {

    @Id
    private UUID id;

    private String provider;
    // Not a foreign key, so notifications for unknown transactions are kept too
    private UUID transactionId;
    private String orderId;
    private String requestId;
    private String providerTransId;
    private String amount;
    private String resultCode;
    // Gateway message, e.g. MoMo "message"
    @Column(length = 1000)
    private String message;
    // Fee part of the amount the gateway charged, so the amount can be reconciled with the transaction
    private String fee;
    // IPN, RETURN_URL, REFUND or SYSTEM
    private String source;
    // Set on a refund event: the late payment event that was refunded
    private UUID refundOfEventId;
    // SUCCESS, DUPLICATE, LATE_PAYMENT_NEED_REFUND, LATE_PAYMENT_REFUNDED, REJECTED, FAILED,
    // REFUND_SUCCESS, REFUND_FAILED, REFUND_TO_WALLET or MANUAL_REFUND_REQUIRED
    private String outcome;

    @Column(columnDefinition = "text")
    private String rawPayload;

    private Instant createdAt;

    @PrePersist
    public void prePersist() {
        this.id = UUID.randomUUID();
        this.createdAt = Instant.now();
    }
}
