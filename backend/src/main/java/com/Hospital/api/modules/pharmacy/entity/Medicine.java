package com.Hospital.api.modules.pharmacy.entity;

import com.Hospital.api.modules.pharmacy.entity.PrescriptionItem;
import com.Hospital.api.modules.inpatient.entity.TreatmentMedicine;
import com.fasterxml.jackson.annotation.JsonBackReference;
import com.Hospital.api.modules.pharmacy.constant.MedicineUnit;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.Nationalized;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@Entity
@Table(name = "medicine")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString(onlyExplicitlyIncluded = true)
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Medicine {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Include
    @ToString.Include
    private int medicineId;

    @Nationalized
    @ToString.Include
    private String medicineName;

    private double price;
    private int quantity;

    private MedicineUnit unit;

    private Date createdAt;
    private Date lastModifiedAt;

    private boolean deleted;

    // --- Relationships ---
    @OneToMany(mappedBy = "medicine")
    @JsonBackReference
    private List<PrescriptionItem> prescriptionItem = new ArrayList<>();

    @OneToMany(mappedBy = "medicine")
    @JsonBackReference
    private List<TreatmentMedicine> treatmentMedicines = new ArrayList<>();

    @PrePersist
    private void onCreate() {
        this.createdAt = new Date();
        this.lastModifiedAt = new Date();
    }

    @PreUpdate
    private void onUpdate() {
        this.lastModifiedAt = new Date();
    }
}