package com.Hospital.api.modules.organization.entity;

import com.Hospital.api.modules.schedule.entity.DoctorSchedule;
import com.Hospital.api.modules.examination.entity.MedicalTest;
import com.fasterxml.jackson.annotation.JsonBackReference;
import com.Hospital.api.modules.organization.constant.ServiceType;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.Nationalized;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "medical_service")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString(onlyExplicitlyIncluded = true)
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class MedicalService {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Include
    @ToString.Include
    private int serviceId;

    @Nationalized
    @ToString.Include
    private String serviceName;

    @Nationalized
    private String description;

    private ServiceType serviceType;

    private double price = 150000;

    private boolean deleted;

    private Instant createdDate;
    private Instant updatedDate;

    // --- Relationships ---
    @ManyToOne(fetch = FetchType.LAZY)
    @JsonBackReference
    private Department department;

    @OneToMany(mappedBy = "medicalService")
    @JsonBackReference
    private List<MedicalTest> medicalTests = new ArrayList<>();

    @OneToMany(mappedBy = "medicalService")
    @JsonBackReference
    private List<Room> rooms = new ArrayList<>();

    @OneToMany(mappedBy = "medicalService")
    @JsonBackReference
    private List<DoctorSchedule> doctorSchedules = new ArrayList<>();

    @PrePersist
    public void prePersist() {
        this.createdDate = Instant.now();
        this.updatedDate = Instant.now();
    }

    @PreUpdate
    public void preUpdate() {
        this.updatedDate = Instant.now();
    }
}