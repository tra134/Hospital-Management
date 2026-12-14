package com.Hospital.api.modules.examination.repository;

import com.Hospital.api.modules.inpatient.entity.HospitalAdmission;
import com.Hospital.api.modules.examination.entity.MedicalExaminationRecord;
import com.Hospital.api.modules.organization.entity.MedicalService;
import com.Hospital.api.modules.examination.entity.MedicalTest;
import com.Hospital.api.modules.organization.entity.Room;
import com.Hospital.api.modules.examination.constant.MedicalTestState;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import com.Hospital.api.modules.patient.entity.Patient;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface MedicalTestRepository extends JpaRepository<MedicalTest, UUID> {
    long countByRoomAndStateAndDeletedIsFalse(Room room,
                                              MedicalTestState state);

    Optional<MedicalTest> findByMedicalTestCodeAndDeletedIsFalse(String medicalTestCode);

    // Results of one patient in a date range; the response reads service, technician and doctor,
    // so they are fetched in the same query. serviceId -1 means every service.
    @EntityGraph(attributePaths = {
            "medicalService", "laboratoryTechnician", "medicalExaminationRecord",
            "medicalExaminationRecord.doctorSchedule", "medicalExaminationRecord.doctorSchedule.doctor"
    })
    @Query("SELECT t FROM MedicalTest t " +
            "WHERE t.medicalExaminationRecord.patient = :patient AND t.deleted = false " +
            "AND t.date BETWEEN :fromDate AND :toDate " +
            "AND (:serviceId = -1 OR t.medicalService.serviceId = :serviceId)")
    List<MedicalTest> findResultsByPatient(
            @Param("patient") Patient patient,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate,
            @Param("serviceId") int serviceId,
            Sort sort
    );

    @Query(value = "SELECT mt FROM MedicalTest mt " +
            "JOIN MedicalExaminationRecord mer ON mt.medicalExaminationRecord = mer " +
            "JOIN Patient p ON mer.patient = p " +
            "WHERE mt.room = :room " +
            "AND mt.deleted = false " +
            "AND LOWER(p.fullName) LIKE LOWER(CONCAT('%', :search, '%')) " +
            "AND mt.state = :state " +
            "ORDER BY mt.queueNumber ASC"
    )
    Page<MedicalTest> findByRoomAndStateAndDeletedIsFalseOrderByQueueNumber(
            Room room,
            String search,
            MedicalTestState state,
            Pageable pageable
    );

    @Query(value = "SELECT mt FROM MedicalTest mt " +
            "JOIN HospitalAdmission ha ON mt.hospitalAdmission = ha " +
            "JOIN MedicalExaminationRecord mer ON ha.medicalExaminationRecord = mer " +
            "JOIN Patient p ON mer.patient = p " +
            "WHERE mt.room = :room " +
            "AND mt.deleted = false " +
            "AND LOWER(p.fullName) LIKE LOWER(CONCAT('%', :search, '%')) " +
            "AND mt.state = :state " +
            "ORDER BY mt.queueNumber ASC"
    )
    Page<MedicalTest> findAdmissionTestByRoomAndStateAndDeletedIsFalseOrderByQueueNumber(
            Room room,
            String search,
            MedicalTestState state,
            Pageable pageable
    );

    List<MedicalTest> findByHospitalAdmissionAndDeletedIsFalse(HospitalAdmission hospitalAdmission);

    List<MedicalTest> findByMedicalExaminationRecordAndDeletedIsFalse(MedicalExaminationRecord medicalExaminationRecord);

    Page<MedicalTest> findByHospitalAdmissionAndDeletedIsFalseOrderByDateDesc(
            HospitalAdmission hospitalAdmission,
            Pageable pageable
    );

    Page<MedicalTest> findByHospitalAdmissionAndMedicalServiceAndDeletedIsFalseOrderByDateDesc(
            HospitalAdmission hospitalAdmission,
            MedicalService medicalService,
            Pageable pageable
    );

    List<MedicalTest> findByHospitalAdmissionAndDateBetweenAndDeletedIsFalse(
            HospitalAdmission hospitalAdmission,
            LocalDate startDate,
            LocalDate endDate
    );
}