package com.Hospital.api.modules.rating.entity;

import com.Hospital.api.modules.booking.entity.Booking;
import com.Hospital.api.modules.staff.entity.Doctor;
import com.Hospital.api.modules.patient.entity.Patient;
import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.Nationalized;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "rating")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString(onlyExplicitlyIncluded = true)
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Rating {

    @Id
    @EqualsAndHashCode.Include
    @ToString.Include
    private UUID ratingId;

    @Nationalized
    private String review;

    @ToString.Include
    private int ratingPoint;

    private Instant createdAt;

    private boolean deleted;

    // --- Relationships ---
    @ManyToOne(fetch = FetchType.LAZY)
    @JsonBackReference
    private Patient patient;

    @ManyToOne(fetch = FetchType.LAZY)
    @JsonBackReference
    private Doctor doctor;

    @OneToOne
    @JoinColumn(
            name = "bookingId",
            referencedColumnName = "bookingId"
    )
    @JsonBackReference
    private Booking booking;

    @PrePersist
    private void onCreate() {
        this.ratingId = UUID.randomUUID();
        this.createdAt = Instant.now();
    }
}