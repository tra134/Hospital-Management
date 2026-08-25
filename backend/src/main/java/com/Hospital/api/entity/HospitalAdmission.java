package com.Hospital.api.entity;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.Hospital.api.constant.HospitalAdmissionState;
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
@Table(name = "hospital_admission")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString(onlyExplicitlyIncluded = true)
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class HospitalAdmission {

    @Id
    @EqualsAndHashCode.Include
    @ToString.Include
    private UUID hospitalAdmissionId;

    @ToString.Include
    private String hospitalAdmissionCode;

    @Nationalized
    private String doctorName;

    private Date admissionDate;

    @Nationalized
    private String diagnosis;

    @Nationalized
    private String symptom;

    @Nationalized
    private String historyOfAllergy;

    @Nationalized
    private String underlyingDisease;

    private double roomFee;
    private double debtFee;
    private double paidFee;
    private double totalFee;
    private Double dischargeFee;

    @ToString.Include
    private HospitalAdmissionState state;

    private Boolean paidDischargeFee;

    private Date createdAt;
    private Date updatedAt;

    private boolean deleted;

    // --- Relationships ---
    @ManyToOne(fetch = FetchType.LAZY)
    @JsonBackReference
    private PatientProfile patientProfile;

    @ManyToOne(fetch = FetchType.LAZY)
    @JsonBackReference
    private Doctor doctor;

    @ManyToOne(fetch = FetchType.LAZY)
    @JsonBackReference
    private Nurse nurse;

    @ManyToOne(fetch = FetchType.LAZY)
    @JsonBackReference
    private Department department;

    @ManyToOne(fetch = FetchType.LAZY)
    @JsonBackReference
    private Room room;

    @OneToMany(mappedBy = "hospitalAdmission")
    @JsonBackReference
    private List<HospitalizationDetail> hospitalizationDetails = new ArrayList<>();

    @OneToMany(mappedBy = "hospitalAdmission")
    @JsonBackReference
    private List<MedicalTest> medicalTests = new ArrayList<>();

    @OneToMany(mappedBy = "hospitalAdmission")
    @JsonBackReference
    private List<Transaction> transactions = new ArrayList<>();

    @OneToOne(mappedBy = "hospitalAdmission", fetch = FetchType.LAZY)
    @JsonBackReference
    private Discharge discharge;

    @OneToOne
    @JoinColumn(name = "medicalExaminationRecordId", referencedColumnName = "medicalExaminationRecordId")
    @JsonBackReference
    private MedicalExaminationRecord medicalExaminationRecord;

    @PrePersist
    public void prePersist() {
        this.hospitalAdmissionId = UUID.randomUUID();
        this.hospitalAdmissionCode = generateAdmissionCode(this.hospitalAdmissionId);
        this.debtFee = 0;
        this.paidFee = 0;
        this.totalFee = 0;
        this.state = HospitalAdmissionState.WAITING_FOR_PAYMENT;
        this.createdAt = new Date();
        this.updatedAt = new Date();
        this.deleted = false;
        this.paidDischargeFee = false;
    }

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = new Date();
    }

    private static String generateAdmissionCode(UUID id) {
        return "HA" + id.toString().substring(0, 13).toUpperCase();
    }
}