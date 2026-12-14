package com.Hospital.api.modules.pharmacy.entity;

import com.Hospital.api.modules.inpatient.entity.Discharge;
import com.Hospital.api.modules.examination.entity.MedicalExaminationRecord;
import com.Hospital.api.modules.staff.entity.Pharmacist;
import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "prescription")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString(onlyExplicitlyIncluded = true)
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Prescription {

    @Id
    @EqualsAndHashCode.Include
    @ToString.Include
    private UUID prescriptionId;

    @ToString.Include
    private String prescriptionCode;

    private double totalCost;

    private Instant createdAt;
    private Instant lastModifiedAt;

    private boolean deleted;

    // --- Relationships ---
    @OneToOne
    @JoinColumn(name = "medicalExaminationRecordId", referencedColumnName = "medicalExaminationRecordId")
    @JsonBackReference
    private MedicalExaminationRecord medicalExaminationRecord;

    @OneToOne
    @JoinColumn(name = "dischargeId", referencedColumnName = "dischargeId")
    @JsonBackReference
    private Discharge discharge;

    @ManyToOne(fetch = FetchType.LAZY)
    @JsonBackReference
    private Pharmacist pharmacist;

    // Latest payment of the medicine fee; the pharmacist dispenses only after it succeeds
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "transactionId", referencedColumnName = "transactionId")
    @JsonBackReference
    private com.Hospital.api.modules.payment.entity.Transaction transaction;

    @OneToMany(mappedBy = "prescription", fetch = FetchType.LAZY)
    @JsonBackReference
    private List<PrescriptionItem> prescriptionItems = new ArrayList<>();

    @PrePersist
    public void prePersist() {
        UUID uuid = UUID.randomUUID();
        this.prescriptionId = uuid;
        this.prescriptionCode = generatePrescriptionCode(uuid);
        this.createdAt = Instant.now();
        this.lastModifiedAt = Instant.now();
        this.deleted = false;
    }

    @PreUpdate
    public void preUpdate() {
        this.lastModifiedAt = Instant.now();
    }

    private static String generatePrescriptionCode(UUID id) {
        return id.toString()
                .substring(0, 13)
                .toUpperCase()
                .replace("-", "");
    }
}