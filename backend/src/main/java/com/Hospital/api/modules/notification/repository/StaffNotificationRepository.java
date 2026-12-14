package com.Hospital.api.modules.notification.repository;

import com.Hospital.api.modules.notification.entity.StaffNotification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface StaffNotificationRepository extends JpaRepository<StaffNotification, UUID> {

    Page<StaffNotification> findByRecipientStaffIdOrderByCreatedAtDesc(UUID recipientStaffId, Pageable pageable);

    Page<StaffNotification> findByRecipientStaffIdAndReadFalseOrderByCreatedAtDesc(UUID recipientStaffId,
                                                                                   Pageable pageable);

    long countByRecipientStaffIdAndReadFalse(UUID recipientStaffId);

    Optional<StaffNotification> findByStaffNotificationIdAndRecipientStaffId(UUID staffNotificationId,
                                                                             UUID recipientStaffId);

    @Modifying
    @Query("UPDATE StaffNotification n SET n.read = true, n.readAt = :now " +
            "WHERE n.recipientStaffId = :staffId AND n.read = false")
    int markAllRead(@Param("staffId") UUID staffId, @Param("now") Instant now);
}
