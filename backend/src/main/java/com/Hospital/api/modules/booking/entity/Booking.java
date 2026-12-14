package com.Hospital.api.modules.booking.entity;

import com.Hospital.api.modules.examination.entity.MedicalExaminationRecord;
import com.Hospital.api.modules.patient.entity.PatientProfile;
import com.Hospital.api.modules.rating.entity.Rating;
import com.Hospital.api.modules.schedule.entity.TimeSlot;
import com.Hospital.api.modules.payment.entity.Transaction;
import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.Nationalized;

import java.time.Instant;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "booking", indexes = {
        @Index(name = "idx_booking_patient_profile_id", columnList = "patient_profile_patient_profile_id"),
        @Index(name = "idx_booking_time_slot_id", columnList = "time_slot_time_slot_id"),
        @Index(name = "idx_booking_transaction_id", columnList = "transaction_transaction_id"),
        @Index(name = "idx_booking_booking_code", columnList = "booking_code")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString(onlyExplicitlyIncluded = true)
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Booking {

    @Id
    @EqualsAndHashCode.Include
    @ToString.Include
    private UUID bookingId;

    @ToString.Include
    private String bookingCode;

    @ToString.Include
    private int queueNumber;

    private BigDecimal servicePrice;

    private boolean rated = false;

    private boolean cancelled = false;

    private boolean deleted = false;

    private Instant createdAt;

    private Instant updatedAt;

    // --- Refund info ---
    private UUID refundedTransactionId;

    private UUID refundedConversationId;

    @Nationalized
    private String refundReason;

    // --- Relationships ---
    @ManyToOne(fetch = FetchType.LAZY)
    @JsonBackReference
    private PatientProfile patientProfile;

    @ManyToOne(fetch = FetchType.LAZY)
    @JsonBackReference
    private TimeSlot timeSlot;

    @OneToOne
    @JoinColumn(
            name = "medicalExaminationRecordId",
            referencedColumnName = "medicalExaminationRecordId"
    )
    @JsonBackReference
    private MedicalExaminationRecord medicalExaminationRecord;

    @OneToOne(mappedBy = "booking", fetch = FetchType.LAZY)
    @JsonBackReference
    private Rating rating;

    @ManyToOne(fetch = FetchType.LAZY)
    @JsonBackReference
    private Transaction transaction;

    @PrePersist
    private void onPersist() {
        this.bookingId = UUID.randomUUID();
        this.bookingCode = generateBookingCode(this.bookingId);
        this.createdAt = Instant.now();
        this.updatedAt = Instant.now();
    }

    @PreUpdate
    private void onUpdate() {
        this.updatedAt = Instant.now();
    }

    private static String generateBookingCode(UUID id) {
        return id.toString()
                .replace("-", "")
                .substring(0, 12)
                .toUpperCase();
    }
}