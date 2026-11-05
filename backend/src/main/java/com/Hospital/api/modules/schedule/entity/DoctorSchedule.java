package com.Hospital.api.modules.schedule.entity;

import com.Hospital.api.modules.staff.entity.Doctor;
import com.Hospital.api.modules.examination.entity.MedicalExaminationRecord;
import com.Hospital.api.modules.organization.entity.MedicalService;
import com.Hospital.api.modules.organization.entity.Room;
import com.Hospital.api.modules.schedule.entity.TimeSlot;
import com.Hospital.api.modules.schedule.constant.ScheduleSession;
import com.Hospital.api.modules.schedule.constant.ScheduleType;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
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

    @Column(nullable = false)
    @ToString.Include
    private LocalDate date;

    @Enumerated(EnumType.STRING)
    @ToString.Include
    private ScheduleSession scheduleSession;

    @Enumerated(EnumType.STRING)
    private ScheduleType scheduleType;

    private boolean deleted;

    private Instant createdDate;
    private Instant updatedDate;

    // --- Relationships ---
    @ManyToOne(fetch = FetchType.LAZY)
    private Doctor doctor;

    @ManyToOne(fetch = FetchType.LAZY)
    private Room room;

    @ManyToOne(fetch = FetchType.LAZY)
    private MedicalService medicalService;

    @OneToMany(mappedBy = "doctorSchedule", fetch = FetchType.LAZY)
    private List<MedicalExaminationRecord> medicalExaminationRecords = new ArrayList<>();

    @OneToMany(mappedBy = "doctorSchedule", fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    private List<TimeSlot> timeSlots = new ArrayList<>();

    @PrePersist
    public void prePersist() {
        Instant now = Instant.now();
        this.createdDate = now;
        this.updatedDate = now;
    }

    @PreUpdate
    public void preUpdate() {
        this.updatedDate = Instant.now();
    }
}