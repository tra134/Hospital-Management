package com.Hospital.api.modules.organization.entity;

import com.Hospital.api.modules.staff.entity.Doctor;
import com.Hospital.api.modules.inpatient.entity.HospitalAdmission;
import com.Hospital.api.modules.organization.entity.MedicalService;
import com.Hospital.api.modules.staff.entity.Nurse;
import com.Hospital.api.modules.organization.entity.Room;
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
    private Doctor headDoctor;

    @OneToMany(mappedBy = "department")
    private List<Doctor> doctors = new ArrayList<>();

    @OneToMany(mappedBy = "department")
    private List<Nurse> nurses = new ArrayList<>();

    @OneToMany(mappedBy = "department")
    private List<Room> rooms = new ArrayList<>();

    @OneToMany(mappedBy = "department")
    private List<MedicalService> medicalServices = new ArrayList<>();

    @OneToMany(mappedBy = "department")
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