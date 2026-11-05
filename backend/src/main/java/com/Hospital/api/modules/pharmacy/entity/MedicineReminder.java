package com.Hospital.api.modules.pharmacy.entity;

import com.Hospital.api.modules.pharmacy.entity.MedicineReminderDetail;
import com.Hospital.api.modules.patient.entity.PatientProfile;
import com.Hospital.api.modules.pharmacy.entity.PrescriptionItem;
import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.*;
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
@Table(name = "medicine_reminder")
@Getter
@Setter
@NoArgsConstructor
@ToString(onlyExplicitlyIncluded = true)
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class MedicineReminder {

    @Id
    @EqualsAndHashCode.Include
    @ToString.Include
    private UUID medicineReminderId;

    @ToString.Include
    private Date startDate;

    @ToString.Include
    private Date endDate;

    private float amount;
    private float remainingAmount;

    private Date createdAt;
    private Date updatedAt;

    private boolean deleted;

    // --- Relationships ---
    @ManyToOne(fetch = FetchType.LAZY)
    @JsonBackReference
    private PrescriptionItem prescriptionItem;

    @ManyToOne(fetch = FetchType.LAZY)
    @JsonBackReference
    private PatientProfile patientProfile;

    @OneToMany(mappedBy = "medicineReminder", cascade = CascadeType.ALL)
    @JsonBackReference
    private List<MedicineReminderDetail> listMedicineReminderDetail = new ArrayList<>();

    @PrePersist
    public void prePersist() {
        this.medicineReminderId = UUID.randomUUID();
        this.createdAt = new Date();
        this.updatedAt = new Date();
        this.deleted = false;
    }

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = new Date();
    }
}