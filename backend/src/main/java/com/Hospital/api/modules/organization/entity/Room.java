package com.Hospital.api.modules.organization.entity;

import com.Hospital.api.modules.organization.entity.Department;
import com.Hospital.api.modules.schedule.entity.DoctorSchedule;
import com.Hospital.api.modules.inpatient.entity.HospitalAdmission;
import com.Hospital.api.modules.organization.entity.MedicalService;
import com.Hospital.api.modules.examination.entity.MedicalTest;
import com.Hospital.api.modules.schedule.entity.NurseSchedule;
import com.fasterxml.jackson.annotation.JsonBackReference;
import com.Hospital.api.modules.organization.constant.RoomType;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.Nationalized;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@Entity
@Table(name = "room")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString(onlyExplicitlyIncluded = true)
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Room {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Include
    @ToString.Include
    private int roomId;

    @Nationalized
    @ToString.Include
    private String roomName;

    @Nationalized
    private String description;

    private boolean deleted;

    private RoomType roomType;
    private Integer beingUsed;
    private Integer capacity;

    // Các thuộc tính này reset lại mỗi ngày
    private Integer medicalTestQueueNumber;
    private Integer medicalTestQueueNumberMax;

    private Date createdDate;
    private Date updatedDate;

    // --- Relationships ---
    @ManyToOne(fetch = FetchType.LAZY)
    @JsonBackReference
    private Department department;

    @ManyToOne(fetch = FetchType.LAZY)
    @JsonBackReference
    private MedicalService medicalService;

    @OneToMany(mappedBy = "room", fetch = FetchType.LAZY)
    @JsonBackReference
    private List<DoctorSchedule> doctorSchedule = new ArrayList<>();

    @OneToMany(mappedBy = "room", fetch = FetchType.LAZY)
    @JsonBackReference
    private List<NurseSchedule> nurseSchedules = new ArrayList<>();

    @OneToMany(mappedBy = "room", fetch = FetchType.LAZY)
    @JsonBackReference
    private List<HospitalAdmission> hospitalAdmissions = new ArrayList<>();

    @OneToMany(mappedBy = "room", fetch = FetchType.LAZY)
    @JsonBackReference
    private List<MedicalTest> medicalTests = new ArrayList<>();

    @PrePersist
    private void onCreate() {
        this.createdDate = new Date();
        this.updatedDate = new Date();
        this.medicalTestQueueNumber = 0;
        this.medicalTestQueueNumberMax = 0;
        this.beingUsed = 0;
    }

    @PreUpdate
    private void onUpdate() {
        this.updatedDate = new Date();
    }
}