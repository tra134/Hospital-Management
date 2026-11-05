package com.Hospital.api.modules.pharmacy.entity;

import com.Hospital.api.modules.pharmacy.entity.Medicine;
import com.Hospital.api.modules.pharmacy.entity.Prescription;
import jakarta.persistence.*;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.Nationalized;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "prescription_item")
@Getter
@Setter
@NoArgsConstructor
@ToString(onlyExplicitlyIncluded = true)
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class PrescriptionItem {

    @Id
    @EqualsAndHashCode.Include
    @ToString.Include
    private UUID prescriptionItemId;

    private String prescriptionCode;

    private int quantity;
    private BigDecimal price;
    private BigDecimal totalCost;
    private int timesPerDay;
    private int days;
    private BigDecimal quantityPerTime;

    private boolean morning;
    private boolean noon;
    private boolean afternoon;
    private boolean evening;

    @Nationalized
    private String dosageInstruction;

    private Instant createdAt;
    private Instant lastModifiedAt;

    private boolean deleted;

    // --- Relationships ---
    @ManyToOne(fetch = FetchType.LAZY)
    private Medicine medicine;

    @ManyToOne(fetch = FetchType.LAZY)
    private Prescription prescription;

    @PrePersist
    private void onCreate() {
        this.prescriptionItemId = UUID.randomUUID();
        Instant now = Instant.now();
        this.createdAt = now;
        this.lastModifiedAt = now;
    }

    @PreUpdate
    private void onUpdate() {
        this.lastModifiedAt = Instant.now();
    }
}