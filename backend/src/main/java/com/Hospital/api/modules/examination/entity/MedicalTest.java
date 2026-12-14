package com.Hospital.api.modules.examination.entity;

import com.Hospital.api.modules.inpatient.entity.HospitalAdmission;
import com.Hospital.api.modules.staff.entity.LaboratoryTechnician;
import com.Hospital.api.modules.organization.entity.MedicalService;
import com.Hospital.api.modules.organization.entity.Room;
import com.Hospital.api.modules.payment.entity.Transaction;
import com.Hospital.api.modules.examination.constant.MedicalTestState;
import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.Nationalized;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "medical_test", indexes = {
        @Index(name = "idx_medical_test_record_id", columnList = "medical_examination_record_medical_examination_record_id"),
        @Index(name = "idx_medical_test_admission_id", columnList = "hospital_admission_hospital_admission_id"),
        @Index(name = "idx_medical_test_room_state_date", columnList = "room_room_id, state, date"),
        @Index(name = "idx_medical_test_code", columnList = "medical_test_code")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString(onlyExplicitlyIncluded = true)
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class MedicalTest {

    @Id
    @EqualsAndHashCode.Include
    @ToString.Include
    private UUID medicalTestId;

    @ToString.Include
    private String medicalTestCode;

    private int queueNumber;

    @Nationalized
    private String note;

    @Nationalized
    private String testResult;

    private BigDecimal price;

    /**
     * URL of the uploaded medical test result file.
     */
    private String resultFileUrl;

    @ToString.Include
    @Enumerated(EnumType.STRING)
    private MedicalTestState state = MedicalTestState.WAITING;

    private LocalDate date;

    private boolean deleted;

    private Instant createdDate;

    private Instant updatedDate;

    // --- Relationships ---

    @ManyToOne(fetch = FetchType.LAZY)
    @JsonBackReference
    private MedicalService medicalService;

    @ManyToOne(fetch = FetchType.LAZY)
    @JsonBackReference
    private MedicalExaminationRecord medicalExaminationRecord;

    @ManyToOne(fetch = FetchType.LAZY)
    @JsonBackReference
    private HospitalAdmission hospitalAdmission;

    @ManyToOne(fetch = FetchType.LAZY)
    @JsonBackReference
    private Room room;

    @ManyToOne(fetch = FetchType.LAZY)
    @JsonBackReference
    private LaboratoryTechnician laboratoryTechnician;

    @OneToOne(
            cascade = CascadeType.ALL,
            fetch = FetchType.LAZY
    )
    @JoinColumn(
            name = "transactionId",
            referencedColumnName = "transactionId"
    )
    @JsonBackReference
    private Transaction transaction;

    // --- Lifecycle callbacks ---

    @PrePersist
    public void prePersist() {
        if (this.medicalTestId == null) {
            this.medicalTestId = UUID.randomUUID();
        }

        if (this.medicalTestCode == null) {
            this.medicalTestCode = generateTestCode(this.medicalTestId);
        }

        Instant now = Instant.now();

        this.createdDate = now;
        this.updatedDate = now;
    }

    @PreUpdate
    public void preUpdate() {
        this.updatedDate = Instant.now();
    }

    private static String generateTestCode(UUID id) {
        return "MT" + id.toString().substring(0, 13);
    }
}

