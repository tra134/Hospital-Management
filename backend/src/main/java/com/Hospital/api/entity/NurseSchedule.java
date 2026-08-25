package com.Hospital.api.entity;

import com.Hospital.api.entity.Room;
import com.fasterxml.jackson.annotation.JsonBackReference;
import com.Hospital.api.constant.ScheduleSession;
import com.Hospital.api.constant.ScheduleType;
import jakarta.persistence.*;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.Nationalized;

import java.util.Date;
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
    private Date date;

    // For EXAMINATION_SCHEDULE Only
    private int dayOfWeek;

    private ScheduleSession scheduleSession;
    private ScheduleType scheduleType;

    private boolean deleted;

    private Date createdDate;
    private Date updatedDate;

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
        this.createdDate = new Date();
        this.updatedDate = new Date();
    }

    @PreUpdate
    public void preUpdate() {
        this.updatedDate = new Date();
    }
}