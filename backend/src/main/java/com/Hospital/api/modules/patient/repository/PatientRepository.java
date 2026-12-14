package com.Hospital.api.modules.patient.repository;

import com.Hospital.api.modules.patient.entity.Patient;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface PatientRepository extends JpaRepository<Patient, UUID> {
    Optional<Patient> findByIdentityNumberAndDeletedIsFalse(String identityNumber);

    // namePattern comes from SearchText.likePattern (accent-free, lower case, LIKE-escaped);
    // the other fields are exact matches on the raw search text.
    @Query("SELECT p FROM Patient p " +
            "WHERE p.fullNameSearch LIKE :namePattern " +
            "OR p.phoneNumber = :exact " +
            "OR p.identityNumber = :exact " +
            "OR p.patientCode = :exact")
    Page<Patient> search(
            @Param("namePattern") String namePattern,
            @Param("exact") String exact,
            Pageable pageable
    );

    Optional<Patient> findPatientByPatientCodeAndDeletedIsFalse(String patientCode);
}