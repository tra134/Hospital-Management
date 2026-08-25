package com.Hospital.api.entity;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.Nationalized;

import java.util.ArrayList;
import java.util.Date;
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

    private Date createdAt;

    private Date lastModifiedAt;

    // --- Relationships ---
    @OneToMany(mappedBy = "department")
    @JsonBackReference
    private List<Doctor> doctors = new ArrayList<>();

    @OneToMany(mappedBy = "department")
    @JsonBackReference
    private List<Nurse> nurses = new ArrayList<>();

    @OneToMany(mappedBy = "department")
    @JsonBackReference
    private List<Room> rooms = new ArrayList<>();

    @OneToMany(mappedBy = "department")
    @JsonBackReference
    private List<MedicalService> medicalServices = new ArrayList<>();

    @OneToMany(mappedBy = "department")
    @JsonBackReference
    private List<HospitalAdmission> hospitalAdmissions = new ArrayList<>();

    @PrePersist
    private void onCreate() {
        this.createdAt = new Date();
        this.lastModifiedAt = new Date();
    }

    @PreUpdate
    private void onUpdate() {
        this.lastModifiedAt = new Date();
    }
}