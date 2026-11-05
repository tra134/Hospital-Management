package com.Hospital.api.modules.inpatient.repository;

import com.Hospital.api.modules.inpatient.entity.HospitalAdmission;
import com.Hospital.api.modules.inpatient.entity.HospitalizationDetail;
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