package com.Hospital.api.modules.schedule.repository;

import com.Hospital.api.modules.schedule.entity.TimeSlot;
import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface TimeSlotRepository extends JpaRepository<TimeSlot, String> {

    // Holds the row lock until the transaction ends, so slot capacity is checked and used one at a time
    // Gives up after 5 s instead of holding a pool connection indefinitely. The hint is only honoured
    // by databases that support a lock wait; for PostgreSQL the lock_timeout in application.yml applies.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints(@QueryHint(name = "jakarta.persistence.lock.timeout", value = "5000"))
    @Query("SELECT t FROM TimeSlot t WHERE t.timeSlotId = :timeSlotId")
    Optional<TimeSlot> findByIdForUpdate(@Param("timeSlotId") String timeSlotId);
}
