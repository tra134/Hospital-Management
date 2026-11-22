package com.Hospital.api.modules.organization.entity;

import com.Hospital.api.modules.staff.entity.Doctor;
import com.Hospital.api.modules.inpatient.entity.HospitalAdmission;
import com.Hospital.api.modules.staff.entity.Nurse;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.Nationalized;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Entity
@Table(name = "department")
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
@ToString(onlyExplicitlyIncluded = true)
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Department {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Include
    @ToString.Include
    private int departmentId;

    @Nationalized
    @ToString.Include
    private String departmentName;

    @Nationalized
    private String description;

    private boolean deleted;

    private Instant createdAt;

    private Instant lastModifiedAt;

    // --- Relationships ---
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "head_doctor_id")
    @JsonIgnore
    private Doctor headDoctor;

    @OneToMany(mappedBy = "department")
    @JsonIgnore
    private List<Doctor> doctors = new ArrayList<>();

    @OneToMany(mappedBy = "department")
    @JsonIgnore
    private List<Nurse> nurses = new ArrayList<>();

    @OneToMany(mappedBy = "department")
    @JsonIgnore
    private List<Room> rooms = new ArrayList<>();

    @OneToMany(mappedBy = "department")
    @JsonIgnore
    private List<MedicalService> medicalServices = new ArrayList<>();

    @OneToMany(mappedBy = "department")
    @JsonIgnore
    private List<HospitalAdmission> hospitalAdmissions = new ArrayList<>();

    @PrePersist
    private void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.lastModifiedAt = now;
    }

    @PreUpdate
    private void onUpdate() {
        this.lastModifiedAt = Instant.now();
    }
}