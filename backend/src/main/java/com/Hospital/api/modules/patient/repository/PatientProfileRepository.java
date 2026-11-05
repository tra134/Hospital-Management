package com.Hospital.api.modules.patient.repository;

import com.Hospital.api.common.constant.Gender;
import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.patient.entity.PatientProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface PatientProfileRepository extends JpaRepository<PatientProfile, UUID> {

    List<PatientProfile> findPatientProfilesByAccountAndDeletedIsFalse(Account account);

    @Query("SELECT p " +
            "FROM PatientProfile p " +
            "WHERE p.fullName LIKE %:patientName% " +
            "AND p.deleted = false " +
            "AND (p.identityNumber LIKE %:identityNumber% OR p.phoneNumber LIKE %:identityNumber%)")

    List<PatientProfile> findPatienProfiles(
            @Param("patientName") String patientName,
            @Param("identityNumber") String identityNumber

    );

    // TODO: rewrite for Postgres — FREETEXTTABLE is SQL Server-only and will fail on Supabase.
    // Needs Postgres full-text search (to_tsvector/to_tsquery + ts_rank), which likely requires
    // a GIN index migration on patient_profile.full_name. See conversation notes before implementing.
    // List<PatientProfile> findPatientProfilesByInfo(
    //         String fullName,
    //         int dateOfBirth,
    //         int provinceId,
    //         Gender gender
    // );
}