package com.Hospital.api.modules.pharmacy.repository;

import com.Hospital.api.modules.patient.entity.PatientProfile;
import com.Hospital.api.modules.pharmacy.entity.Prescription;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PrescriptionRepository extends JpaRepository<Prescription, UUID> {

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
}
