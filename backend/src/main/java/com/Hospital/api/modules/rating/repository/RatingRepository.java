package com.Hospital.api.modules.rating.repository;

import com.Hospital.api.modules.staff.entity.Doctor;
import com.Hospital.api.modules.rating.entity.Rating;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Repository
public interface RatingRepository extends JpaRepository<Rating, UUID> {
    long countByDoctorAndDeletedIsFalse(Doctor doctor);

    Page<Rating> findByDoctorAndDeletedIsFalse(Doctor doctor, Pageable pageable);

    @Query("SELECT r.ratingPoint AS ratingPoint, COUNT(r) AS total FROM Rating r " +
            "WHERE r.doctor = :doctor AND r.deleted = false GROUP BY r.ratingPoint")
    List<RatingPointCount> countByRatingPoint(@Param("doctor") Doctor doctor);

    interface RatingPointCount {
        int getRatingPoint();

        long getTotal();
    }

    // Reads only the columns the doctor list shows, so the eager booking association is not loaded.
    // The patient name comes from a scalar subquery to keep the plain rating scan order.
    @Query("SELECT r.doctor.staffId AS doctorId, r.ratingPoint AS ratingPoint, r.review AS review, " +
            "r.createdAt AS createdAt, r.deleted AS deleted, " +
            "(SELECT p.fullName FROM Patient p WHERE p = r.patient) AS patientName " +
            "FROM Rating r WHERE r.doctor.staffId IN :doctorIds")
    List<DoctorRating> findDoctorRatings(@Param("doctorIds") Collection<UUID> doctorIds);

    interface DoctorRating {
        UUID getDoctorId();

        int getRatingPoint();

        String getReview();

        Instant getCreatedAt();

        boolean isDeleted();

        String getPatientName();
    }
}