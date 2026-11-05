package com.Hospital.api.modules.inpatient.entity;

import com.Hospital.api.modules.inpatient.entity.HospitalizationDetail;
import com.Hospital.api.modules.pharmacy.entity.Medicine;
import com.Hospital.api.modules.pharmacy.constant.MedicineUnit;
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

    private BigDecimal quantityPerTime;
    private BigDecimal quantity;
    private BigDecimal unitPrice;
    private BigDecimal totalAmount;

    @Nationalized
    private String note;

    private boolean morning;
    private boolean afternoon;
    private boolean evening;
    private boolean night;

    private boolean deleteFromTomorrow;
    private boolean deleted;

    private Instant createdAt;
    private Instant lastModifiedAt;

    private LocalDate usageDate;

    // --- Relationships ---
    @ManyToOne(fetch = FetchType.LAZY)
    private HospitalizationDetail hospitalizationDetail;

    @ManyToOne(fetch = FetchType.LAZY)
    private Medicine medicine;

    @PrePersist
    private void onCreate() {
        this.treatmentMedicineId = UUID.randomUUID();
        Instant now = Instant.now();
        this.createdAt = now;
        this.lastModifiedAt = now;
    }

    @PreUpdate
    private void onUpdate() {
        this.lastModifiedAt = Instant.now();
    }
}