package com.Hospital.api.modules.rating.repository;

import com.Hospital.api.modules.staff.entity.Doctor;
import com.Hospital.api.modules.rating.entity.Rating;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface RatingRepository extends JpaRepository<Rating, UUID> {
    long countByDoctorAndDeletedIsFalse(Doctor doctor);

    List<Rating> findByDoctorAndDeletedIsFalseOrderByRatingPointDescCreatedAtDesc(Doctor doctor);

    Optional<Rating> findByBooking_BookingId(UUID bookingId);
}