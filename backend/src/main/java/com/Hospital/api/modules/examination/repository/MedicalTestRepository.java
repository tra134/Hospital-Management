package com.Hospital.api.modules.examination.repository;

import com.Hospital.api.modules.inpatient.entity.HospitalAdmission;
import com.Hospital.api.modules.examination.entity.MedicalExaminationRecord;
import com.Hospital.api.modules.organization.entity.MedicalService;
import com.Hospital.api.modules.examination.entity.MedicalTest;
import com.Hospital.api.modules.organization.entity.Room;
import com.Hospital.api.modules.examination.constant.MedicalTestState;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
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