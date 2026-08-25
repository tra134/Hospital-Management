package com.Hospital.api.entity;

import com.fasterxml.jackson.annotation.JsonBackReference;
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
import java.util.UUID;

@Entity
@Table(name = "hospitalization_detail")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString(onlyExplicitlyIncluded = true)
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class HospitalizationDetail {

    @Id
    @EqualsAndHashCode.Include
    @ToString.Include
    private UUID hospitalizationDetailId;

    @ToString.Include
    private Date hospitalizationDate;

    @Nationalized
    private String diagnosis;

    @Nationalized
    private String symptom;

    @Nationalized
    private String diseaseProgression;

    @Nationalized
    private String temperature;

    @Nationalized
    private String bloodPressure;

    @Nationalized
    private String heartRate;

    private double totalFee;

    private Date updatedAt;

    // --- Relationships ---
    @ManyToOne(fetch = FetchType.LAZY)
    @JsonBackReference
    private HospitalAdmission hospitalAdmission;

    @ManyToOne(fetch = FetchType.LAZY)
    @JsonBackReference
    private Doctor treatingDoctor;

    @ManyToOne(fetch = FetchType.LAZY)
    @JsonBackReference
    private Nurse nurse;

    @OneToMany(mappedBy = "hospitalizationDetail")
    @JsonBackReference
    private List<TreatmentMedicine> treatmentMedicines = new ArrayList<>();

    @PrePersist
    public void prePersist() {
        this.hospitalizationDetailId = UUID.randomUUID();
        this.updatedAt = new Date();
    }

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = new Date();
    }
}