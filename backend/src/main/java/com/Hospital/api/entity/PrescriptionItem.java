package com.Hospital.api.entity;

import com.Hospital.api.entity.Prescription;
import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.Nationalized;

import java.util.Date;
import java.util.UUID;

@Entity
@Table(name = "prescription_item")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString(onlyExplicitlyIncluded = true)
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class PrescriptionItem {

    @Id
    @EqualsAndHashCode.Include
    @ToString.Include
    private UUID prescriptionItemId;

    private String prescriptionCode;

    private int quantity;
    private double price;
    private double totalCost;
    private int timesPerDay;
    private int days;
    private float quantityPerTime;

    private boolean morning;
    private boolean noon;
    private boolean afternoon;
    private boolean evening;

    @Nationalized
    private String dosageInstruction;

    private Date createdAt;
    private Date lastModifiedAt;

    private boolean deleted;

    // --- Relationships ---
    @ManyToOne(fetch = FetchType.LAZY)
    @JsonBackReference
    private Medicine medicine;

    @ManyToOne(fetch = FetchType.LAZY)
    @JsonBackReference
    private Prescription prescription;

    @PrePersist
    private void onCreate() {
        this.prescriptionItemId = UUID.randomUUID();
        this.createdAt = new Date();
        this.lastModifiedAt = new Date();
    }

    @PreUpdate
    private void onUpdate() {
        this.lastModifiedAt = new Date();
    }
}