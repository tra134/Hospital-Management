package com.Hospital.api.modules.inpatient.entity;

import com.Hospital.api.modules.organization.entity.Department;
import com.Hospital.api.modules.staff.entity.Doctor;
import com.Hospital.api.modules.examination.entity.Icd10Code;
import com.Hospital.api.modules.examination.entity.MedicalExaminationRecord;
import com.Hospital.api.modules.examination.entity.MedicalTest;
import com.Hospital.api.modules.staff.entity.Nurse;
import com.Hospital.api.modules.patient.entity.PatientProfile;
import com.Hospital.api.modules.organization.entity.Room;
import com.Hospital.api.modules.payment.entity.Transaction;
import com.Hospital.api.modules.inpatient.constant.DepartmentTransferState;
import com.Hospital.api.modules.inpatient.constant.HospitalAdmissionState;
import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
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
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import static java.time.Instant.now;

@Entity
@Table(name = "hospital_admission", indexes = {
        @Index(name = "idx_hospital_admission_patient_profile_id", columnList = "patient_profile_patient_profile_id"),
        @Index(name = "idx_hospital_admission_doctor_id", columnList = "doctor_staff_id"),
        @Index(name = "idx_hospital_admission_nurse_id", columnList = "nurse_staff_id"),
        @Index(name = "idx_hospital_admission_department_id", columnList = "department_department_id"),
        @Index(name = "idx_hospital_admission_room_id", columnList = "room_room_id"),
        @Index(name = "idx_hospital_admission_state", columnList = "state")
})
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

    private LocalDate admissionDate;

    @Nationalized
    private String diagnosis;

    @Nationalized
    private String symptom;

    @Nationalized
    private String historyOfAllergy;

    @Nationalized
    private String underlyingDisease;

    private BigDecimal roomFee;

    private BigDecimal debtFee;

    private BigDecimal paidFee;

    private BigDecimal totalFee;

    private BigDecimal dischargeFee;

    @ToString.Include
    @Enumerated(EnumType.STRING)
    private HospitalAdmissionState state;

    private Boolean paidDischargeFee;

    private Instant createdAt;

    private Instant updatedAt;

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

    @OneToMany(mappedBy = "hospitalAdmission")
    @JsonBackReference
    private List<DepartmentTransfer> departmentTransfers = new ArrayList<>();

    @OneToOne(mappedBy = "hospitalAdmission", fetch = FetchType.LAZY)
    @JsonBackReference
    private Discharge discharge;

    @OneToOne
    @JoinColumn(
            name = "medicalExaminationRecordId",
            referencedColumnName = "medicalExaminationRecordId"
    )
    @JsonBackReference
    private MedicalExaminationRecord medicalExaminationRecord;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "icd_code")
    @JsonBackReference
    private Icd10Code icd10;

    // --- Lifecycle callbacks ---

    @PrePersist
    public void prePersist() {

        if (this.hospitalAdmissionId == null) {
            this.hospitalAdmissionId = UUID.randomUUID();
        }

        if (this.hospitalAdmissionCode == null) {
            this.hospitalAdmissionCode =
                    generateAdmissionCode(this.hospitalAdmissionId);
        }

        // BigDecimal initialization
        if (this.debtFee == null) {
            this.debtFee = BigDecimal.ZERO;
        }

        if (this.paidFee == null) {
            this.paidFee = BigDecimal.ZERO;
        }

        if (this.totalFee == null) {
            this.totalFee = BigDecimal.ZERO;
        }

        if (this.roomFee == null) {
            this.roomFee = BigDecimal.ZERO;
        }

        if (this.dischargeFee == null) {
            this.dischargeFee = BigDecimal.ZERO;
        }

        if (this.state == null) {
            this.state = HospitalAdmissionState.WAITING_FOR_PAYMENT;
        }

        this.createdAt = now();
        this.updatedAt = now();

        this.deleted = false;

        if (this.paidDischargeFee == null) {
            this.paidDischargeFee = false;
        }
    }

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = now();
    }

    // --- Utility methods ---

    /** Accepted transfers, oldest first. Each one closes a stay in the room the patient left. */
    public List<DepartmentTransfer> getAcceptedTransfers() {
        if (departmentTransfers == null) {
            return List.of();
        }
        return departmentTransfers.stream()
                .filter(t -> t.getState() == DepartmentTransferState.ACCEPTED)
                .sorted(Comparator.comparing(DepartmentTransfer::getRespondedAt))
                .toList();
    }

    /** First day of the stay in the current room: the day of the last accepted transfer, or the admission day. */
    public LocalDate getCurrentRoomStartDate() {
        List<DepartmentTransfer> accepted = getAcceptedTransfers();
        return accepted.isEmpty() ? admissionDate : accepted.get(accepted.size() - 1).getTransferDate();
    }

    private static String generateAdmissionCode(UUID id) {
        return "HA" + id.toString()
                .substring(0, 13)
                .toUpperCase();
    }
}
