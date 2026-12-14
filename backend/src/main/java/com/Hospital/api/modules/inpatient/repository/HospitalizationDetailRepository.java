package com.Hospital.api.modules.inpatient.repository;

import com.Hospital.api.modules.inpatient.entity.HospitalAdmission;
import com.Hospital.api.modules.inpatient.entity.HospitalizationDetail;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface HospitalizationDetailRepository extends JpaRepository<HospitalizationDetail, UUID> {

    Optional<HospitalizationDetail> findFirstByHospitalAdmissionAndHospitalizationDateOrderByHospitalizationDetailIdAsc(
            HospitalAdmission hospitalAdmission,
            LocalDate hospitalizationDate
    );

    // Days that already hold more than one row (old data); the unique constraint cannot be created while they exist.
    @Query("SELECT d.hospitalAdmission.hospitalAdmissionCode, d.hospitalizationDate, COUNT(d) " +
            "FROM HospitalizationDetail d " +
            "GROUP BY d.hospitalAdmission.hospitalAdmissionCode, d.hospitalizationDate " +
            "HAVING COUNT(d) > 1")
    List<Object[]> findDuplicateDays();
}