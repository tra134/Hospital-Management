package com.Hospital.api.modules.inpatient.entity;

import com.Hospital.api.modules.staff.entity.Doctor;
import com.Hospital.api.modules.staff.entity.Nurse;
import jakarta.persistence.*;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.Nationalized;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(
        name = "hospitalization_detail",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_hospitalization_detail_admission_date",
                columnNames = {"hospital_admission_hospital_admission_id", "hospitalization_date"}
        )
)
@Getter
@Setter
@NoArgsConstructor
@ToString(onlyExplicitlyIncluded = true)
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class HospitalizationDetail {

    @Id
    @EqualsAndHashCode.Include
    @ToString.Include
    private UUID hospitalizationDetailId;

    @ToString.Include
    private LocalDate hospitalizationDate;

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

    private BigDecimal totalFee;

    private Instant updatedAt;

    // --- Relationships ---
    @ManyToOne(fetch = FetchType.LAZY)
    private HospitalAdmission hospitalAdmission;

    @ManyToOne(fetch = FetchType.LAZY)
    private Doctor treatingDoctor;

    @ManyToOne(fetch = FetchType.LAZY)
    private Nurse nurse;

    @OneToMany(mappedBy = "hospitalizationDetail")
    private List<TreatmentMedicine> treatmentMedicines = new ArrayList<>();

    @PrePersist
    public void prePersist() {
        this.hospitalizationDetailId = UUID.randomUUID();
        this.updatedAt = Instant.now();
    }

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = Instant.now();
    }
}