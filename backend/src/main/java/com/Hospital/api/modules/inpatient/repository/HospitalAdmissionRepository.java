package com.Hospital.api.modules.inpatient.repository;

import com.Hospital.api.modules.inpatient.constant.HospitalAdmissionState;
import com.Hospital.api.modules.inpatient.entity.HospitalAdmission;
import com.Hospital.api.modules.organization.entity.Room;
import com.Hospital.api.modules.patient.entity.Patient;
import com.Hospital.api.modules.patient.entity.PatientProfile;
import jakarta.persistence.LockModeType;
import com.Hospital.api.modules.organization.entity.Department;
import com.Hospital.api.modules.staff.entity.Doctor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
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

    Page<HospitalAdmission> findByDoctorAndStateAndDeletedIsFalseOrderByAdmissionDateDesc(
            Doctor doctor, HospitalAdmissionState state, Pageable pageable);

    Page<HospitalAdmission> findByDepartmentAndStateAndDeletedIsFalseOrderByAdmissionDateDesc(
            Department department, HospitalAdmissionState state, Pageable pageable);

    Optional<HospitalAdmission> findByHospitalAdmissionCodeAndDeletedIsFalse(String hospitalAdmissionCode);

    Optional<HospitalAdmission> findByHospitalAdmissionIdAndDeletedIsFalse(UUID hospitalAdmissionId);

    @Query("SELECT DISTINCT a.patientProfile.patient.patientId FROM HospitalAdmission a " +
            "WHERE a.deleted = false AND a.department.departmentId = :departmentId")
    List<UUID> findDistinctPatientIdsByDepartment(@Param("departmentId") int departmentId);

    // An admission is open until the patient is discharged.
    @Query("SELECT COUNT(a) FROM HospitalAdmission a WHERE a.deleted = false " +
            "AND a.state <> com.Hospital.api.modules.inpatient.constant.HospitalAdmissionState.DISCHARGED " +
            "AND a.patientProfile = :profile AND a.hospitalAdmissionId <> :excludeId")
    long countOpenByPatientProfile(@Param("profile") PatientProfile profile, @Param("excludeId") UUID excludeId);

    @Query("SELECT COUNT(a) FROM HospitalAdmission a WHERE a.deleted = false " +
            "AND a.state <> com.Hospital.api.modules.inpatient.constant.HospitalAdmissionState.DISCHARGED " +
            "AND a.patientProfile.patient = :patient AND a.hospitalAdmissionId <> :excludeId")
    long countOpenByPatient(@Param("patient") Patient patient, @Param("excludeId") UUID excludeId);

    // Row locks that make "check for an open admission, then create one" safe against a second request.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Patient p WHERE p.patientId = :patientId")
    Optional<Patient> lockPatient(@Param("patientId") UUID patientId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM PatientProfile p WHERE p.patientProfileId = :patientProfileId")
    Optional<PatientProfile> lockPatientProfile(@Param("patientProfileId") UUID patientProfileId);
}
