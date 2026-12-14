package com.Hospital.api.modules.patient.entity;

import com.Hospital.api.common.util.SearchText;
import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.booking.entity.Booking;
import com.Hospital.api.modules.inpatient.entity.HospitalAdmission;
import com.Hospital.api.modules.examination.entity.MedicalExaminationRecord;
import com.Hospital.api.modules.pharmacy.entity.MedicineReminder;
import com.Hospital.api.modules.address.entity.Nation;
import com.Hospital.api.modules.address.entity.Ward;
import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonIgnore;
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

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "patient_profile", indexes = {
        @Index(name = "idx_patient_profile_full_name_search", columnList = "fullNameSearch"),
        @Index(name = "idx_patient_profile_account_id", columnList = "account_user_id"),
        @Index(name = "idx_patient_profile_patient_id", columnList = "patient_patient_id"),
        @Index(name = "idx_patient_profile_ward_id", columnList = "ward_ward_id"),
        @Index(name = "idx_patient_profile_identity_number", columnList = "identityNumber"),
        @Index(name = "idx_patient_profile_phone_number", columnList = "phoneNumber")
})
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

    // Accent-free lowercase copy of fullName, kept in sync by the lifecycle callbacks.
    private String fullNameSearch;

    private String phoneNumber;
    private String email;
    private Gender gender;
    private String identityNumber;

    @Nationalized
    private String streetName;

    private LocalDate dateOfBirth;

    private Instant createdAt;
    private Instant lastModifiedAt;

    private boolean deleted;

    // --- OTP (sensitive — never expose via toString/equals) ---
    @JsonIgnore
    private String otp;
    @JsonIgnore
    private Integer otpCount;

    @JsonIgnore
    private Instant otpExpiredAt;
    @JsonIgnore
    private Instant otpCreatedAt;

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
        this.createdAt = Instant.now();
        this.lastModifiedAt = Instant.now();
        this.fullNameSearch = SearchText.normalize(this.fullName);
    }

    @PreUpdate
    private void onUpdate() {
        this.lastModifiedAt = Instant.now();
        this.fullNameSearch = SearchText.normalize(this.fullName);
    }
}