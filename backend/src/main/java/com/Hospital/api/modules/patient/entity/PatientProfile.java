package com.Hospital.api.modules.patient.entity;

import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.booking.entity.Booking;
import com.Hospital.api.modules.inpatient.entity.HospitalAdmission;
import com.Hospital.api.modules.examination.entity.MedicalExaminationRecord;
import com.Hospital.api.modules.pharmacy.entity.MedicineReminder;
import com.Hospital.api.modules.address.entity.Nation;
import com.Hospital.api.modules.patient.entity.Patient;
import com.Hospital.api.modules.address.entity.Ward;
import com.fasterxml.jackson.annotation.JsonBackReference;
import com.Hospital.api.common.constant.Gender;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.Nationalized;
import org.springframework.cglib.core.Local;

import java.time.LocalDate;
import java.util.Date;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "patient_profile")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(onlyExplicitlyIncluded = true)
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class PatientProfile {

    @Id
    @EqualsAndHashCode.Include
    @ToString.Include
    private UUID patientProfileId;

    @Nationalized
    @ToString.Include
    private String fullName;

    private String phoneNumber;
    private String email;
    private Gender gender;
    private String identityNumber;

    @Nationalized
    private String streetName;

    private LocalDate dateOfBirth;

    private Date createdAt;
    private Date lastModifiedAt;

    private boolean deleted;

    // --- OTP (sensitive — never expose via toString/equals) ---
    private String otp;
    private Integer otpCount;

    private Date otpExpiredAt;
    private Date otpCreatedAt;

    // --- Relationships ---
    @ManyToOne(fetch = FetchType.LAZY)
    @JsonBackReference
    private Ward ward;

    @ManyToOne(fetch = FetchType.LAZY)
    @JsonBackReference
    private Account account;

    @ManyToOne(fetch = FetchType.LAZY)
    @JsonBackReference
    private Patient patient;

    @ManyToOne(fetch = FetchType.LAZY)
    @JsonBackReference
    private Nation nation;

    @OneToMany(mappedBy = "patientProfile")
    @JsonBackReference
    @Builder.Default
    private List<MedicalExaminationRecord> medicalExaminationRecords = new java.util.ArrayList<>();

    @OneToMany(mappedBy = "patientProfile")
    @JsonBackReference
    @Builder.Default
    private List<Booking> bookings = new java.util.ArrayList<>();

    @OneToMany(mappedBy = "patientProfile")
    @JsonBackReference
    @Builder.Default
    private List<MedicineReminder> medicineReminders = new java.util.ArrayList<>();

    @OneToMany(mappedBy = "patientProfile")
    @JsonBackReference
    @Builder.Default
    private List<HospitalAdmission> hospitalAdmissions = new java.util.ArrayList<>();

    @PrePersist
    private void onCreate() {
        this.patientProfileId = UUID.randomUUID();
        this.createdAt = new Date();
        this.lastModifiedAt = new Date();
    }

    @PreUpdate
    private void onUpdate() {
        this.lastModifiedAt = new Date();
    }
}