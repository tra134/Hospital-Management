package com.Hospital.api.modules.pharmacy.repository;

import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.pharmacy.entity.MedicineReminderDetail;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface MedicineReminderDetailRepository extends JpaRepository<MedicineReminderDetail, UUID> {

    // after < reminderTime < before, not yet received, used or ignored
    @Query("SELECT mrd FROM MedicineReminderDetail mrd " +
            "WHERE mrd.reminderTime > :after AND mrd.reminderTime < :before " +
            "AND mrd.received = false AND mrd.used = false AND mrd.ignore = false " +
            "AND mrd.deleted = false")
    List<MedicineReminderDetail> findPendingForNotification(
            @Param("after") LocalDateTime after,
            @Param("before") LocalDateTime before
    );

    // MedicineReminderDetail has no "id" property, so a derived query would not start
    @Query("SELECT mrd FROM MedicineReminderDetail mrd " +
            "WHERE mrd.medicineReminderDetailId = :id AND mrd.deleted = false")
    Optional<MedicineReminderDetail> findByIdAndDeletedFalse(@Param("id") UUID id);

    @Query("SELECT mrd FROM MedicineReminderDetail mrd " +
            "WHERE mrd.medicineReminder.medicineReminderId = :medicineReminderId " +
            "AND mrd.deleted = false")
    List<MedicineReminderDetail> findByMedicineReminderId(
            @Param("medicineReminderId") UUID medicineReminderId
    );

    @Query("SELECT mrd FROM MedicineReminderDetail mrd " +
            "WHERE mrd.medicineReminder.medicineReminderId = :medicineReminderId " +
            "AND mrd.medicineReminderDetailId = :medicineReminderDetailId " +
            "AND mrd.deleted = false " +
            "AND mrd.account = :account")
    Optional<MedicineReminderDetail> findByReminderAndId(
            @Param("medicineReminderId") UUID medicineReminderId,
            @Param("medicineReminderDetailId") UUID medicineReminderDetailId,
            @Param("account") Account account
    );

    // from <= reminderTime < toExclusive
    @Query("SELECT mrd FROM MedicineReminderDetail mrd JOIN FETCH mrd.medicineReminder mr " +
            "WHERE mrd.account = :account " +
            "AND mrd.deleted = false AND mr.deleted = false " +
            "AND mrd.reminderTime >= :from AND mrd.reminderTime < :toExclusive " +
            "ORDER BY mrd.reminderTime ASC")
    List<MedicineReminderDetail> findByAccountAndReminderTimeBetween(
            @Param("account") Account account,
            @Param("from") LocalDateTime from,
            @Param("toExclusive") LocalDateTime toExclusive
    );
}
