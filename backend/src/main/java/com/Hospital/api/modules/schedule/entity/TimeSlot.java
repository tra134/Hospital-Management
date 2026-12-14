package com.Hospital.api.modules.schedule.entity;

import com.Hospital.api.modules.booking.entity.Booking;
import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.*;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.time.Instant;
import java.util.ArrayList;
import java.time.LocalDate;
import java.util.List;

@Entity
@Table(name = "time_slot", indexes = {
        @Index(name = "idx_time_slot_doctor_schedule_id", columnList = "doctor_schedule_doctor_schedule_id"),
        @Index(name = "idx_time_slot_date", columnList = "date")
})
@Getter
@Setter
@NoArgsConstructor
@ToString(onlyExplicitlyIncluded = true)
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class TimeSlot {

    @Id
    @EqualsAndHashCode.Include
    @ToString.Include
    private String timeSlotId;

    @ToString.Include
    private int maxSlot;

    @ToString.Include
    private int currentSlot;

    private int startNumber;

    private int timeId;

    private LocalDate date;
    private Instant createdAt;
    private Instant updatedAt;

    private boolean deleted;

    @ManyToOne(fetch = FetchType.LAZY)
    @JsonBackReference
    private DoctorSchedule doctorSchedule;

    @OneToMany(mappedBy = "timeSlot", fetch = FetchType.LAZY)
    @JsonBackReference
    private List<Booking> bookings = new ArrayList<>();

    public TimeSlot(DoctorSchedule doctorSchedule, int maxSlot, int startNumber, int timeId) {
        this.doctorSchedule = doctorSchedule;
        this.date = doctorSchedule.getDate();
        this.maxSlot = maxSlot;
        this.currentSlot = 0;
        this.startNumber = startNumber;
        this.timeId = timeId;
        this.timeSlotId = buildTimeSlotId(timeId, doctorSchedule);
        this.deleted = false;
    }

    @PrePersist
    private void onPersist() {
        this.createdAt = Instant.now();
        this.updatedAt = Instant.now();
    }

    @PreUpdate
    private void onUpdate() {
        this.updatedAt = Instant.now();
    }

    private static String buildTimeSlotId(int timeId, DoctorSchedule doctorSchedule) {
        return timeId + "-" + doctorSchedule.getDoctorScheduleId();
    }
}