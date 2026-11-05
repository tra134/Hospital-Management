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

    List<PatientProfile> findPatientProfiles(
            @Param("patientName") String patientName,
            @Param("identityNumber") String identityNumber

    );

    // TODO: plain case-insensitive match stands in for SQL Server FREETEXTTABLE ranking;
    // proper Postgres full-text search is tracked in work_on_improvement.md.
    @Query("SELECT p FROM PatientProfile p " +
            "WHERE LOWER(p.fullName) LIKE LOWER(CONCAT('%', :fullName, '%')) " +
            "AND FUNCTION('date_part', 'year', p.dateOfBirth) = :yearOfBirth " +
            "AND p.ward.district.province.provinceId = :provinceId " +
            "AND p.gender = :gender " +
            "AND p.deleted = false " +
            "ORDER BY p.fullName")
    List<PatientProfile> findPatientProfilesByInfo(
            @Param("fullName") String fullName,
            @Param("yearOfBirth") int yearOfBirth,
            @Param("provinceId") int provinceId,
            @Param("gender") Gender gender
    );
}
