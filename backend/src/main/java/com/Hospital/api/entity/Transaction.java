package com.Hospital.api.entity;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.Hospital.api.constant.PaymentType;
import com.Hospital.api.constant.TransactionStatus;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "transactions")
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
    private double amount;

    private Double fee = 0D;

    @ToString.Include
    private TransactionStatus status;

    private Date createdAt;
    private Date lastModifiedAt;

    private boolean deleted;

    private String bankCode;
    private String paymentMethod;
    private String origin;
    private String momoTransactionId;
    private PaymentType paymentType;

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
        this.createdAt = new Date();
        this.lastModifiedAt = new Date();
        this.status = TransactionStatus.PENDING;
    }

    @PreUpdate
    public void preUpdate() {
        this.lastModifiedAt = new Date();
    }
}