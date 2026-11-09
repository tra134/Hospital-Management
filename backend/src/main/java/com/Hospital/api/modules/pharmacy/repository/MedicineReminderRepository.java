package com.Hospital.api.modules.pharmacy.repository;

import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.patient.entity.PatientProfile;
import com.Hospital.api.modules.pharmacy.entity.MedicineReminder;
import com.Hospital.api.modules.pharmacy.entity.PrescriptionItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface MedicineReminderRepository extends JpaRepository<MedicineReminder, UUID> {

    List<MedicineReminder> findByPatientProfileAndPrescriptionItemAndDeletedIsFalseOrderByCreatedAtDesc(
            PatientProfile patientProfile,
            PrescriptionItem prescriptionItem
    );

    @Query("SELECT mr FROM MedicineReminder mr " +
            "WHERE mr.patientProfile.account = :account " +
            "AND mr.deleted = false " +
            "AND mr.medicineReminderId = :medicineReminderId")
    Optional<MedicineReminder> findByAccountAndId(
            @Param("account") Account account,
            @Param("medicineReminderId") UUID medicineReminderId
    );

    // Deleted, or ended before the given date
    @Query("SELECT mr FROM MedicineReminder mr " +
            "WHERE mr.patientProfile = :patientProfile " +
            "AND (mr.deleted = true OR mr.endDate < :today)")
    List<MedicineReminder> findEndedOrDeleted(
            @Param("patientProfile") PatientProfile patientProfile,
            @Param("today") LocalDate today
    );

    // Not deleted and still valid on the given date (the last day counts)
    @Query("SELECT mr FROM MedicineReminder mr " +
            "WHERE mr.patientProfile = :patientProfile " +
            "AND mr.deleted = false " +
            "AND mr.endDate >= :today")
    List<MedicineReminder> findActive(
            @Param("patientProfile") PatientProfile patientProfile,
            @Param("today") LocalDate today
    );
}
