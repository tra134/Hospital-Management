package com.Hospital.api.entity;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.Hospital.api.constant.MedicalTestState;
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
@Table(name = "medical_test")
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

    private double price;

    private String resultFileUrl; // Bên lab (xét nghiệm) sẽ upload file kết quả lên đây

    @ToString.Include
    private MedicalTestState state = MedicalTestState.WAITING;

    private Date date;

    private boolean deleted;

    private Date createdDate;
    private Date updatedDate;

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

    @OneToOne(cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @JoinColumn(name = "transactionId", referencedColumnName = "transactionId")
    @JsonBackReference
    private Transaction transaction;

    @PrePersist
    public void prePersist() {
        this.medicalTestId = UUID.randomUUID();
        this.medicalTestCode = generateTestCode(this.medicalTestId);
        this.createdDate = new Date();
        this.updatedDate = new Date();
    }

    @PreUpdate
    public void preUpdate() {
        this.updatedDate = new Date();
    }

    private static String generateTestCode(UUID id) {
        return "MT" + id.toString().substring(0, 13);
    }
}