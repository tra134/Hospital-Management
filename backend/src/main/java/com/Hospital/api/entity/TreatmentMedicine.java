package com.Hospital.api.entity;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.Hospital.api.constant.MedicineUnit;
import jakarta.persistence.*;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.Nationalized;

import java.util.Date;
import java.util.UUID;

@Entity
@Table(name = "treatment_medicine")
@Getter
@Setter
@NoArgsConstructor
@ToString(onlyExplicitlyIncluded = true)
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class TreatmentMedicine {

    @Id
    @EqualsAndHashCode.Include
    @ToString.Include
    private UUID treatmentMedicineId;

    @Nationalized
    private String medicineName;

    private MedicineUnit unit;

    private double quantityPerTime;
    private double quantity;
    private double unitPrice;
    private double totalAmount;

    @Nationalized
    private String note;

    private boolean morning;
    private boolean afternoon;
    private boolean evening;
    private boolean night;

    private boolean deleteFromTomorrow;
    private boolean deleted;

    private Date createdAt;

    private Date lastModifiedAt;

    private Date usageDate;

    // --- Relationships ---
    @ManyToOne(fetch = FetchType.LAZY)
    @JsonBackReference
    private HospitalizationDetail hospitalizationDetail;

    @ManyToOne(fetch = FetchType.LAZY)
    @JsonBackReference
    private Medicine medicine;

    @PrePersist
    private void onCreate() {
        this.treatmentMedicineId = UUID.randomUUID();
        this.createdAt = new Date();
        this.lastModifiedAt = new Date();
    }

    @PreUpdate
    private void onUpdate() {
        this.lastModifiedAt = new Date();
    }
}