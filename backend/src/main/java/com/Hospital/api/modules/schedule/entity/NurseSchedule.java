package com.Hospital.api.modules.schedule.entity;

import com.Hospital.api.modules.staff.entity.Nurse;
import com.Hospital.api.modules.organization.entity.Room;
import com.fasterxml.jackson.annotation.JsonBackReference;
import com.Hospital.api.modules.schedule.constant.ScheduleSession;
import com.Hospital.api.modules.schedule.constant.ScheduleType;
import jakarta.persistence.*;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.Nationalized;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "nurse_schedule")
@Getter
@Setter
@NoArgsConstructor
@ToString(onlyExplicitlyIncluded = true)
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class NurseSchedule {

    @Id
    @EqualsAndHashCode.Include
    @ToString.Include
    private UUID nurseScheduleId;

    @Nationalized
    @ToString.Include
    private String nurseName;

    private String roomName;

    // For INPATIENT_SCHEDULE Only
    @ToString.Include
    private LocalDate date;

    // For EXAMINATION_SCHEDULE Only
    private int dayOfWeek;

    private ScheduleSession scheduleSession;
    private ScheduleType scheduleType;

    private boolean deleted;

    private Instant createdDate;
    private Instant updatedDate;

    // --- Relationships ---
    @ManyToOne(fetch = FetchType.LAZY)
    @JsonBackReference
    private Nurse nurse;

    @ManyToOne(fetch = FetchType.LAZY)
    @JsonBackReference
    private Room room;

    @PrePersist
    public void prePersist() {
        this.nurseScheduleId = UUID.randomUUID();
        this.createdDate = Instant.now();
        this.updatedDate = Instant.now();
    }

    @PreUpdate
    public void preUpdate() {
        this.updatedDate = Instant.now();
    }
}