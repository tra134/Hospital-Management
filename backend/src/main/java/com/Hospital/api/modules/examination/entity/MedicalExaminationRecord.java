package com.Hospital.api.modules.examination.entity;

import com.Hospital.api.modules.booking.entity.Booking;
import com.Hospital.api.modules.schedule.entity.DoctorSchedule;
import com.Hospital.api.modules.inpatient.entity.HospitalAdmission;
import com.Hospital.api.modules.patient.entity.Patient;
import com.Hospital.api.modules.patient.entity.PatientProfile;
import com.Hospital.api.modules.pharmacy.entity.Prescription;
import com.fasterxml.jackson.annotation.JsonBackReference;
import com.Hospital.api.modules.examination.constant.MedicalExamState;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.Nationalized;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "medical_examination_record", indexes = {
        @Index(name = "idx_medical_examination_record_doctor_schedule_id", columnList = "doctor_schedule_doctor_schedule_id"),
        @Index(name = "idx_medical_examination_record_patient_id", columnList = "patient_patient_id"),
        @Index(name = "idx_medical_examination_record_patient_profile_id", columnList = "patient_profile_patient_profile_id"),
        @Index(name = "idx_medical_examination_record_state", columnList = "state")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString(onlyExplicitlyIncluded = true)
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class MedicalExaminationRecord {

    @Id
    @EqualsAndHashCode.Include
    @ToString.Include
    private UUID medicalExaminationRecordId;

    @Nationalized
    private String symptom;

    @Nationalized
    private String diagnosis;

    private LocalDate reExaminationDate; // ngày tái khám (nếu có)
    private UUID previousDoctorScheduleId; // lịch khám trước đó

    @ToString.Include
    private MedicalExamState state = MedicalExamState.WAITING;

    private boolean deleted;

    private Instant createdDate;
    private Instant updatedDate;

    // --- Relationships ---
    @OneToOne(mappedBy = "medicalExaminationRecord", fetch = FetchType.LAZY)
    @JsonBackReference
    private Booking booking;

    @ManyToOne(fetch = FetchType.LAZY)
    @JsonBackReference
    private DoctorSchedule doctorSchedule;

    @ManyToOne(fetch = FetchType.LAZY)
    @JsonBackReference
    private Patient patient;

    @ManyToOne(fetch = FetchType.LAZY)
    @JsonBackReference
    private PatientProfile patientProfile;

    @OneToMany(mappedBy = "medicalExaminationRecord", fetch = FetchType.LAZY)
    @JsonBackReference
    private List<MedicalTest> medicalTest = new ArrayList<>();

    @OneToOne(mappedBy = "medicalExaminationRecord", fetch = FetchType.LAZY)
    @JsonBackReference
    private Prescription prescription;  // đơn thuốc

    @OneToOne(mappedBy = "medicalExaminationRecord", fetch = FetchType.LAZY)
    @JsonBackReference
    private HospitalAdmission hospitalAdmission;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "icd_code")
    @JsonBackReference
    private Icd10Code icd10;

    @PrePersist
    public void prePersist() {
        this.medicalExaminationRecordId = UUID.randomUUID();
        this.createdDate = Instant.now();
        this.updatedDate = Instant.now();
    }

    @PreUpdate
    public void preUpdate() {
        this.updatedDate = Instant.now();
    }
}