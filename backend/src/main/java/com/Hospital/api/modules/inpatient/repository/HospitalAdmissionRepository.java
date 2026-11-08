package com.Hospital.api.modules.inpatient.repository;

import com.Hospital.api.modules.inpatient.constant.HospitalAdmissionState;
import com.Hospital.api.modules.inpatient.entity.HospitalAdmission;
import com.Hospital.api.modules.organization.entity.Room;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface HospitalAdmissionRepository extends JpaRepository<HospitalAdmission, UUID> {

    List<HospitalAdmission> findByRoomAndStateAndPatientProfile_FullNameContainingIgnoreCaseAndDeletedIsFalse(
            Room room,
            HospitalAdmissionState state,
            String patientProfileFullName
    );

    Optional<HospitalAdmission> findByHospitalAdmissionCodeAndDeletedIsFalse(String hospitalAdmissionCode);

    Optional<HospitalAdmission> findByHospitalAdmissionIdAndDeletedIsFalse(UUID hospitalAdmissionId);

    List<HospitalAdmission> findByRoomAndStateAndPatientProfile_FullNameContaining(Room room,
                                                                                   HospitalAdmissionState state,
                                                                                   String patientProfileFullName);

    @Query("SELECT DISTINCT a.patientProfile.patient.patientId FROM HospitalAdmission a " +
            "WHERE a.deleted = false AND a.department.departmentId = :departmentId")
    List<UUID> findDistinctPatientIdsByDepartment(@Param("departmentId") int departmentId);
}