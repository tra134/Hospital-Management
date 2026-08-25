package com.Hospital.api.entity;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.Hospital.api.constant.ScheduleSession;
import com.Hospital.api.constant.ScheduleType;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "doctor_schedule")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString(onlyExplicitlyIncluded = true)
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class DoctorSchedule {

    @Id
    @EqualsAndHashCode.Include
    @ToString.Include
    private UUID doctorScheduleId;

    @ToString.Include
    private int slot = 0;

    @ToString.Include
    private int queueNumber = 0;

    private int dayOfWeek = 0;

    @ToString.Include
    private Date date;

    @ToString.Include
    private ScheduleSession scheduleSession;
    private ScheduleType scheduleType;

    private boolean deleted;

    private Date createdDate;
    private Date updatedDate;

    // --- Relationships ---
    @ManyToOne(fetch = FetchType.LAZY)
    @JsonBackReference
    private Doctor doctor;

    @ManyToOne(fetch = FetchType.LAZY)
    @JsonBackReference
    private Room room;

    @ManyToOne(fetch = FetchType.LAZY)
    @JsonBackReference
    private MedicalService medicalService;

    @OneToMany(mappedBy = "doctorSchedule", fetch = FetchType.LAZY)
    @JsonBackReference
    private List<MedicalExaminationRecord> medicalExaminationRecords = new ArrayList<>();

    @OneToMany(mappedBy = "doctorSchedule", fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    @JsonBackReference
    private List<TimeSlot> timeSlots = new ArrayList<>();

    @PrePersist
    public void prePersist() {
        this.createdDate = new Date();
        this.updatedDate = new Date();
    }

    @PreUpdate
    public void preUpdate() {
        this.updatedDate = new Date();
    }
}