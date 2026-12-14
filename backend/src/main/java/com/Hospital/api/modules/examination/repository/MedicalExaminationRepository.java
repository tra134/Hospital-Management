package com.Hospital.api.modules.examination.repository;

import com.Hospital.api.modules.organization.entity.Department;
import com.Hospital.api.modules.staff.entity.Doctor;
import com.Hospital.api.modules.schedule.entity.DoctorSchedule;
import com.Hospital.api.modules.examination.entity.MedicalExaminationRecord;
import com.Hospital.api.modules.organization.entity.MedicalService;
import com.Hospital.api.modules.patient.entity.Patient;
import com.Hospital.api.modules.patient.entity.PatientProfile;
import com.Hospital.api.modules.examination.constant.MedicalExamState;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface MedicalExaminationRepository extends JpaRepository<MedicalExaminationRecord, UUID> {

    Optional<MedicalExaminationRecord> findByBooking_BookingCodeAndDeletedIsFalse(String bookingCode);

    @Query("SELECT m FROM MedicalExaminationRecord m LEFT JOIN m.booking b " +
            "WHERE m.deleted = false " +
            "AND m.patientProfile.fullName LIKE CONCAT('%', :patientName, '%') " +
            "AND (" +
            "(m.doctorSchedule = :doctorSchedule AND m.state = :waitingState) " +
            "OR (" +
            "m.doctorSchedule != :doctorSchedule " +
            "AND (m.state = :waitingState OR m.state = :processingState) " +
            "AND m.doctorSchedule.medicalService = :medicalService " +
            "AND m.doctorSchedule.date BETWEEN :startDate AND :endDate" +
            ")" +
            ") " +
            "ORDER BY m.doctorSchedule.date, b.queueNumber"
    )
    Page<MedicalExaminationRecord> findWaitingAndAnotherScheduleExamRecord(
            @Param("doctorSchedule") DoctorSchedule doctorSchedule,
            @Param("medicalService") MedicalService medicalService,
            @Param("patientName") String patientName,
            @Param("waitingState") MedicalExamState waitingState,
            @Param("processingState") MedicalExamState processingState,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            Pageable pageable
    );

    @Query("SELECT m FROM MedicalExaminationRecord m LEFT JOIN m.booking b " +
            "WHERE m.deleted = false " +
            "AND m.patientProfile.fullName LIKE CONCAT('%', :patientName, '%') " +
            "AND m.doctorSchedule = :doctorSchedule " +
            "AND m.state = :processingState " +
            "ORDER BY b.queueNumber"
    )
    Page<MedicalExaminationRecord> findProcessingExamRecord(
            @Param("doctorSchedule") DoctorSchedule doctorSchedule,
            @Param("patientName") String patientName,
            @Param("processingState") MedicalExamState processingState,
            Pageable pageable
    );

    long countByDoctorScheduleAndStateAndDeletedIsFalse(DoctorSchedule doctorSchedule,
                                                        MedicalExamState state);

    List<MedicalExaminationRecord> findByPatientAndDeletedIsFalseAndStateAndMedicalExaminationRecordIdNotOrderByDoctorSchedule_DateDesc(
            Patient patient,
            MedicalExamState state,
            UUID excludedRecordId
    );

    Page<MedicalExaminationRecord> findByPatientProfileAndDeletedIsFalseAndStateOrderByDoctorSchedule_CreatedDateDesc(
            PatientProfile patientProfile,
            MedicalExamState state,
            Pageable pageable
    );

    @Query("SELECT CAST(m.createdDate AS DATE), COUNT(m) " +
            "FROM MedicalExaminationRecord m " +
            "WHERE (m.createdDate BETWEEN :startDate AND :endDate) " +
            "AND m.deleted = false AND m.doctorSchedule.doctor.staffId = :doctorId " +
            "GROUP BY CAST(m.createdDate AS DATE) " +
            "ORDER BY CAST(m.createdDate AS DATE) ASC")
    List<Object[]> countPatientsByCreatedAtBetweenAndDeletedIsFalse(
            @Param("startDate") Instant startDate,
            @Param("endDate") Instant endDate,
            @Param("doctorId") UUID doctorId
    );

    long countByDeletedIsFalseAndStateInAndDoctorSchedule_Doctor(List<MedicalExamState> medicalExamStates,
                                                                 Doctor doctor);

    @Query("SELECT DISTINCT m.patient.patientId FROM MedicalExaminationRecord m " +
            "WHERE m.deleted = false " +
            "AND m.doctorSchedule.doctor.department.departmentId = :departmentId")
    List<UUID> findDistinctPatientIdsByDepartment(@Param("departmentId") int departmentId);
}