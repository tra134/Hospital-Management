package com.Hospital.api.modules.patient.entity;

import com.Hospital.api.common.util.SearchText;
import com.Hospital.api.modules.examination.entity.MedicalExaminationRecord;
import com.Hospital.api.modules.rating.entity.Rating;
import com.fasterxml.jackson.annotation.JsonBackReference;
import com.Hospital.api.common.constant.Gender;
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
@Table(name = "patient", indexes = {
        @Index(name = "idx_patient_full_name_search", columnList = "fullNameSearch"),
        @Index(name = "idx_patient_phone_number", columnList = "phoneNumber"),
        @Index(name = "idx_patient_identity_number", columnList = "identityNumber"),
        @Index(name = "idx_patient_patient_code", columnList = "patientCode")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString(onlyExplicitlyIncluded = true)
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Patient {

    @Id
    @EqualsAndHashCode.Include
    @ToString.Include
    private UUID patientId;

    @ToString.Include
    private String patientCode;

    @Nationalized
    @ToString.Include
    protected String fullName;

    // Accent-free lowercase copy of fullName, kept in sync by the lifecycle callbacks.
    protected String fullNameSearch;

    protected String phoneNumber;

    protected String identityNumber;

    protected LocalDate dateOfBirth;

    protected Gender gender;

    protected Instant createdAt;

    protected Instant lastModifiedAt;

    protected boolean deleted;

    // --- Relationships ---
    @OneToMany(mappedBy = "patient")
    @JsonBackReference
    private List<MedicalExaminationRecord> medicalExaminationRecords = new ArrayList<>();

    @OneToMany(mappedBy = "patient")
    @JsonBackReference
    private List<PatientProfile> patientProfiles = new ArrayList<>();

    @OneToMany(mappedBy = "patient")
    @JsonBackReference
    private List<Rating> ratings = new ArrayList<>();

    @PrePersist
    private void onCreate() {
        this.patientId = UUID.randomUUID();
        this.patientCode = generatePatientCode(this.patientId);
        this.createdAt = Instant.now();
        this.lastModifiedAt = Instant.now();
        this.fullNameSearch = SearchText.normalize(this.fullName);
    }

    @PreUpdate
    private void onUpdate() {
        this.lastModifiedAt = Instant.now();
        this.fullNameSearch = SearchText.normalize(this.fullName);
    }

    private static String generatePatientCode(UUID id) {
        return "BN" + id.toString().substring(0, 8).toUpperCase();
    }
}