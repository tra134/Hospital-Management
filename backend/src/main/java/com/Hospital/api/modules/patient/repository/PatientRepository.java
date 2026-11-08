package com.Hospital.api.modules.patient.repository;

import com.Hospital.api.modules.patient.entity.Patient;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PatientRepository extends JpaRepository<Patient, UUID> {
    Optional<Patient> findByIdentityNumberAndDeletedIsFalse(String identityNumber);

    Page<Patient> findPaginationByOrderByDeleted(Pageable pageable);

    List<Patient> findAll();

    // Case-insensitive substring match on the name; replaces the SQL Server-only FREETEXT search.
    // TODO: accent-insensitive and ranked search is a postponed improvement (see havent_done.md).
    @Query("SELECT p FROM Patient p " +
            "WHERE LOWER(p.fullName) LIKE LOWER(CONCAT('%', :fullName, '%')) " +
            "OR p.phoneNumber = :phoneNumber " +
            "OR p.identityNumber = :identityNumber")
    List<Patient> searchByFullNameOrPhoneNumberOrIdentityNumber(
            @Param("fullName") String fullName,
            @Param("phoneNumber") String phoneNumber,
            @Param("identityNumber") String identityNumber
    );

    Optional<Patient> findPatientByPatientCodeAndDeletedIsFalse(String patientCode);
}