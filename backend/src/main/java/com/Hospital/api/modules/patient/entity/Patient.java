package com.Hospital.api.modules.patient.entity;

import com.Hospital.api.modules.examination.entity.MedicalExaminationRecord;
import com.Hospital.api.modules.patient.entity.PatientProfile;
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

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "patient")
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

    protected String phoneNumber;

    protected String identityNumber;

    protected LocalDate dateOfBirth;

    protected Gender gender;

    protected Date createdAt;

    protected Date lastModifiedAt;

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
        this.createdAt = new Date();
        this.lastModifiedAt = new Date();
    }

    @PreUpdate
    private void onUpdate() {
        this.lastModifiedAt = new Date();
    }

    private static String generatePatientCode(UUID id) {
        return "BN" + id.toString().substring(0, 8).toUpperCase();
    }
}