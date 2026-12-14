package com.Hospital.api.modules.followup.entity;

import com.Hospital.api.modules.followup.constant.FollowUpSource;
import com.Hospital.api.modules.followup.constant.FollowUpState;
import com.Hospital.api.modules.patient.entity.PatientProfile;
import jakarta.persistence.*;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.Nationalized;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * A reminder that a patient was asked to come back on a date. It only reminds: it books no slot.
 * There is one reminder per source record, so changing the date on the record updates it.
 */
@Entity
@Table(
        name = "follow_up_reminder",
        uniqueConstraints = @UniqueConstraint(name = "uk_follow_up_reminder_source", columnNames = {"source_type", "source_id"})
)
@Getter
@Setter
@ToString(onlyExplicitlyIncluded = true)
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class FollowUpReminder {

    @Id
    @EqualsAndHashCode.Include
    @ToString.Include
    private UUID followUpReminderId;

    @Column(name = "source_type")
    @Enumerated(EnumType.STRING)
    private FollowUpSource sourceType;

    @Column(name = "source_id")
    private UUID sourceId;

    private LocalDate followUpDate;

    @Nationalized
    private String departmentName;

    @Nationalized
    private String doctorName;

    @Enumerated(EnumType.STRING)
    @ToString.Include
    private FollowUpState state;

    private Instant sentAt;
    private Instant createdAt;
    private Instant updatedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    private PatientProfile patientProfile;

    @PrePersist
    private void onCreate() {
        if (this.followUpReminderId == null) {
            this.followUpReminderId = UUID.randomUUID();
        }
        if (this.state == null) {
            this.state = FollowUpState.PENDING;
        }
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    @PreUpdate
    private void onUpdate() {
        this.updatedAt = Instant.now();
    }
}
