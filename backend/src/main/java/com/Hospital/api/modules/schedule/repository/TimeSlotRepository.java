package com.Hospital.api.modules.schedule.repository;

import com.Hospital.api.modules.schedule.entity.TimeSlot;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface TimeSlotRepository extends JpaRepository<TimeSlot, String> {

    // Holds the row lock until the transaction ends, so slot capacity is checked and used one at a time
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM TimeSlot t WHERE t.timeSlotId = :timeSlotId")
    Optional<TimeSlot> findByIdForUpdate(@Param("timeSlotId") String timeSlotId);
}
