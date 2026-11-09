package com.Hospital.api.modules.staff.repository;

import com.Hospital.api.modules.staff.constant.Degree;
import com.Hospital.api.modules.schedule.constant.ScheduleSession;
import com.Hospital.api.modules.schedule.constant.ScheduleType;
import com.Hospital.api.modules.organization.entity.Department;
import com.Hospital.api.modules.staff.entity.Doctor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface DoctorRepository extends JpaRepository<Doctor, UUID> {

    List<Doctor> findByDepartmentIsNull();

    List<Doctor> findByDepartmentIsNullAndDeletedIsFalse();

    long countByDeletedFalse();

    Optional<Doctor> findByStaffIdAndDepartment(UUID staffId,
                                                Department department);

    Page<Doctor> findByFullNameContainingAndDeletedFalseAndDepartment(String fullName,
                                                                      Department department,
                                                                      Pageable pageable);

    long countByDeletedFalseAndDepartment(Department department);

    @Query("SELECT d " +
            "FROM Doctor d " +
            "WHERE d.deleted = false " +
            "AND d.department.departmentName LIKE %:departmentName% " +
            "AND d.fullName LIKE %:fullName% " +
            "AND (:degree IS NULL OR d.degree = :degree) " +
            "AND (" +
            "   SELECT COUNT(ds) " +
            "   FROM DoctorSchedule ds " +
            "   WHERE ds.doctor = d " +
            "   AND ds.date > :today " +
            "   AND ds.deleted = false " +
            "   AND ds.scheduleType = :examinationType " +
            ") > 0")
    Page<Doctor> findDoctorsForBooking(
            @Param("fullName") String fullName,
            @Param("degree") Degree degree,
            @Param("departmentName") String departmentName,
            @Param("today") LocalDate today,
            @Param("examinationType") ScheduleType examinationType,
            Pageable pageable
    );

    List<Doctor> findAllByHeadOfDepartmentIsTrue();

    // Consider replacing with a Pageable parameter (PageRequest.of(0, 5)) for portability.
    @Query(value = "SELECT d FROM Doctor d WHERE d.department.departmentId = :departmentId AND d.deleted = false ORDER BY d.rating DESC LIMIT 5")
    List<Doctor> findTop5DoctorsByDepartment(@Param("departmentId") int departmentId);

    List<Doctor> findByDepartmentAndDeletedIsFalse(Department department);

    @Query("SELECT d FROM Doctor d WHERE d.department = :department AND " +
            "d.deleted = false AND " +
            "NOT EXISTS (SELECT ds FROM DoctorSchedule ds WHERE ds.doctor = d AND " +
            "ds.date = :date AND ds.scheduleSession = :scheduleSession)")
    List<Doctor> findActiveDoctorsForExamination(
            @Param("department") Department department,
            @Param("date") LocalDate date,
            @Param("scheduleSession") ScheduleSession scheduleSession
    );

    @Query("SELECT d FROM Doctor d WHERE d.department = :department AND " +
            "d.deleted = false AND " +
            "NOT EXISTS (SELECT ds FROM DoctorSchedule ds WHERE ds.doctor = d AND " +
            "ds.date = :date AND ds.scheduleType = :scheduleType AND ds.scheduleSession = :scheduleSession)")
    List<Doctor> findActiveDoctorsForNonExamination(
            @Param("department") Department department,
            @Param("date") LocalDate date,
            @Param("scheduleType") ScheduleType scheduleType,
            @Param("scheduleSession") ScheduleSession scheduleSession
    );

    long countByDepartmentAndDeletedIsFalse(Department department);

    // Note: appears to duplicate findByDepartmentAndDeletedIsFalse above — confirm intent.
    List<Doctor> findDoctorsByDepartmentAndDeletedIsFalse(Department department);

    Optional<Doctor> findByDepartmentAndHeadOfDepartmentIsTrue(Department department);

    @Query(value = "SELECT d FROM Doctor d " +
            "WHERE d.deleted IN :deleted " +
            "AND d.department.departmentId IN :departmentIds " +
            "AND d.fullName LIKE %:fullName%"
    )
    Page<Doctor> findDoctor(
            @Param("fullName") String fullName,
            @Param("deleted") List<Boolean> deleted,
            @Param("departmentIds") List<Integer> departmentIds,
            Pageable pageable
    );
}