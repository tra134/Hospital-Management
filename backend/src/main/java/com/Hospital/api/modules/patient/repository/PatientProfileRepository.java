package com.Hospital.api.modules.patient.repository;

import com.Hospital.api.common.constant.Gender;
import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.patient.entity.PatientProfile;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface PatientProfileRepository extends JpaRepository<PatientProfile, UUID> {

    // The item response reads patient, nation and the ward -> district -> province chain.
    @EntityGraph(attributePaths = {"patient", "nation", "ward", "ward.district", "ward.district.province"})
    List<PatientProfile> findPatientProfilesByAccountAndDeletedIsFalse(Account account);

    @EntityGraph(attributePaths = {"patient", "nation", "ward", "ward.district", "ward.district.province"})
    @Query("SELECT p " +
            "FROM PatientProfile p " +
            "WHERE p.fullNameSearch LIKE :namePattern " +
            "AND p.deleted = false " +
            "AND (p.identityNumber LIKE %:identityNumber% OR p.phoneNumber LIKE %:identityNumber%)")

    List<PatientProfile> findPatientProfiles(
            @Param("namePattern") String namePattern,
            @Param("identityNumber") String identityNumber

    );

    // namePattern comes from SearchText.likePattern.
    @EntityGraph(attributePaths = {"patient", "nation", "ward", "ward.district", "ward.district.province"})
    @Query("SELECT p FROM PatientProfile p " +
            "WHERE p.fullNameSearch LIKE :namePattern " +
            "AND FUNCTION('date_part', 'year', p.dateOfBirth) = :yearOfBirth " +
            "AND p.ward.district.province.provinceId = :provinceId " +
            "AND p.gender = :gender " +
            "AND p.deleted = false " +
            "ORDER BY p.fullNameSearch")
    List<PatientProfile> findPatientProfilesByInfo(
            @Param("namePattern") String namePattern,
            @Param("yearOfBirth") int yearOfBirth,
            @Param("provinceId") int provinceId,
            @Param("gender") Gender gender
    );
}
