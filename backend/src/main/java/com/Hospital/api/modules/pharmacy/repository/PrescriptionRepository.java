package com.Hospital.api.modules.pharmacy.repository;

import com.Hospital.api.modules.examination.constant.MedicalExamState;
import com.Hospital.api.modules.patient.entity.PatientProfile;
import com.Hospital.api.modules.pharmacy.entity.Prescription;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PrescriptionRepository extends JpaRepository<Prescription, UUID> {

    // Row lock so two pharmacists cannot dispense the same prescription. Needs a transaction.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Prescription p WHERE p.prescriptionId = :prescriptionId")
    Optional<Prescription> findByIdForUpdate(@Param("prescriptionId") UUID prescriptionId);

    Optional<Prescription> findByPrescriptionCodeAndDeletedIsFalse(String prescriptionCode);

    @Query("SELECT p FROM Prescription p " +
            "WHERE p.medicalExaminationRecord.patientProfile = :patientProfile " +
            "AND p.prescriptionId = :prescriptionId " +
            "AND p.deleted = false")
    Optional<Prescription> findByPatientProfileAndPrescriptionId(
            @Param("patientProfile") PatientProfile patientProfile,
            @Param("prescriptionId") UUID prescriptionId
    );

    // fromInclusive <= createdAt < toExclusive
    @Query("SELECT p FROM Prescription p " +
            "WHERE p.medicalExaminationRecord.patientProfile = :patientProfile " +
            "AND p.createdAt >= :fromInclusive AND p.createdAt < :toExclusive " +
            "AND p.deleted = false " +
            "ORDER BY p.createdAt DESC")
    List<Prescription> findByPatientProfileAndDateBetween(
            @Param("patientProfile") PatientProfile patientProfile,
            @Param("fromInclusive") Instant fromInclusive,
            @Param("toExclusive") Instant toExclusive
    );

    @Query("SELECT p FROM Prescription p " +
            "WHERE p.medicalExaminationRecord.patientProfile = :patientProfile " +
            "AND p.prescriptionCode = :prescriptionCode " +
            "AND p.deleted = false " +
            "ORDER BY p.createdAt DESC")
    List<Prescription> findByPatientProfileAndPrescriptionCode(
            @Param("patientProfile") PatientProfile patientProfile,
            @Param("prescriptionCode") String prescriptionCode
    );

    // Waiting for a pharmacist: not dispensed, has a live item, and the examination (if any) is done.
    @Query(value = "SELECT p FROM Prescription p LEFT JOIN p.medicalExaminationRecord r " +
            "WHERE p.pharmacist IS NULL AND p.deleted = false " +
            "AND (r IS NULL OR r.state = :doneState) " +
            "AND EXISTS (SELECT i FROM PrescriptionItem i WHERE i.prescription = p AND i.deleted = false) " +
            "ORDER BY p.createdAt ASC",
            countQuery = "SELECT COUNT(p) FROM Prescription p LEFT JOIN p.medicalExaminationRecord r " +
                    "WHERE p.pharmacist IS NULL AND p.deleted = false " +
                    "AND (r IS NULL OR r.state = :doneState) " +
                    "AND EXISTS (SELECT i FROM PrescriptionItem i WHERE i.prescription = p AND i.deleted = false)")
    Page<Prescription> findPendingForDispense(
            @Param("doneState") MedicalExamState doneState,
            Pageable pageable
    );
}
