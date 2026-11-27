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
    // SUCCESS, DUPLICATE, LATE_PAYMENT_NEED_REFUND, REJECTED or FAILED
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
