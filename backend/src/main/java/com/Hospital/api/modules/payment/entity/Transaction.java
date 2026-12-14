package com.Hospital.api.modules.payment.entity;

import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.booking.entity.Booking;
import com.Hospital.api.modules.staff.entity.Cashier;
import com.Hospital.api.modules.inpatient.entity.Discharge;
import com.Hospital.api.modules.inpatient.entity.HospitalAdmission;
import com.Hospital.api.modules.examination.entity.MedicalTest;
import com.fasterxml.jackson.annotation.JsonBackReference;
import com.Hospital.api.modules.payment.constant.PaymentType;
import com.Hospital.api.modules.payment.constant.TransactionStatus;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static java.time.Instant.now;

@Entity
@Table(name = "transactions", indexes = {
        @Index(name = "idx_transactions_account_id", columnList = "account_user_id"),
        @Index(name = "idx_transactions_hospital_admission_id", columnList = "hospital_admission_hospital_admission_id"),
        @Index(name = "idx_transactions_status_expires_at", columnList = "status, expires_at")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString(onlyExplicitlyIncluded = true)
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Transaction {

    @Id
    @EqualsAndHashCode.Include
    @ToString.Include
    private UUID transactionId;

    @ToString.Include
    private BigDecimal amount;

    private BigDecimal fee;

    @ToString.Include
    private TransactionStatus status;

    private Instant createdAt;
    private Instant lastModifiedAt;

    private boolean deleted;

    private String bankCode;
    private String paymentMethod;
    private String origin;
    private String momoTransactionId;
    private PaymentType paymentType;

    // Set only for MoMo and VNPay, which can be paid later; the expiry job fails it after this time
    private Instant expiresAt;

    @Column(length = 32)
    private String failureReason;

    // Optimistic lock: two concurrent notifications for one transaction cannot both be applied.
    // The default fills rows that existed before this column was added.
    @Version
    @Column(columnDefinition = "bigint default 0")
    private Long version;

    // --- Relationships ---
    @OneToMany(mappedBy = "transaction")
    @JsonBackReference
    private List<Booking> bookings = new ArrayList<>();

    @OneToOne(mappedBy = "transaction", fetch = FetchType.LAZY)
    @JsonBackReference
    private MedicalTest medicalTest;

    @OneToOne(mappedBy = "transaction", fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    @JsonBackReference
    private Discharge discharge;

    @ManyToOne(fetch = FetchType.LAZY)
    @JsonBackReference
    private HospitalAdmission hospitalAdmission;

    @ManyToOne(fetch = FetchType.LAZY)
    @JsonBackReference
    private Account account;

    @ManyToOne(fetch = FetchType.LAZY)
    @JsonBackReference
    private Cashier cashier;

    @PrePersist
    public void prePersist() {
        this.transactionId = UUID.randomUUID();
        this.createdAt = now();
        this.lastModifiedAt = now();
        this.status = TransactionStatus.PENDING;
    }

    @PreUpdate
    public void preUpdate() {
        this.lastModifiedAt = now();
    }
}