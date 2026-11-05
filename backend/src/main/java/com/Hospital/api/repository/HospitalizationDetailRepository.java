package com.Hospital.api.repository;

import com.Hospital.api.entity.HospitalAdmission;
import com.Hospital.api.entity.HospitalizationDetail;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface HospitalizationDetailRepository extends JpaRepository<HospitalizationDetail, UUID> {

    Optional<HospitalizationDetail> findByHospitalAdmissionAndHospitalizationDate(
            HospitalAdmission hospitalAdmission,
            LocalDate hospitalizationDate
    );
}