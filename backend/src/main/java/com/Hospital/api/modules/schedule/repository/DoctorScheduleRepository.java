package com.Hospital.api.modules.schedule.repository;

import com.Hospital.api.modules.schedule.constant.ScheduleSession;
import com.Hospital.api.modules.schedule.constant.ScheduleType;
import com.Hospital.api.modules.staff.entity.Doctor;
import com.Hospital.api.modules.schedule.entity.DoctorSchedule;
import com.Hospital.api.modules.organization.entity.Room;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface DoctorScheduleRepository extends JpaRepository<DoctorSchedule, UUID> {

    Optional<DoctorSchedule> findByRoomAndDateAndScheduleSessionAndDeletedIsFalse(
            Room room,
            LocalDate date,
            ScheduleSession scheduleSession
    );

    DoctorSchedule findByRoomAndScheduleSessionAndDateAndDeletedIsFalse(
            Room room,
            ScheduleSession scheduleSession,
            LocalDate date
    );

    List<DoctorSchedule> findByRoomAndDateOrderByScheduleSession(
            Room room,
            LocalDate date
    );

    Optional<DoctorSchedule> findByDoctorAndDateAndScheduleSessionAndDeletedIsFalse(
            Doctor doctor,
            LocalDate date,
            ScheduleSession scheduleSession
    );

    List<DoctorSchedule> findByDoctorAndScheduleSessionAndDeletedIsFalse(
            Doctor doctor,
            ScheduleSession scheduleSession
    );

    List<DoctorSchedule> findByDoctorAndScheduleSessionAndScheduleTypeAndDeletedIsFalse(
            Doctor doctor,
            ScheduleSession scheduleSession,
            ScheduleType scheduleType
    );

    List<DoctorSchedule> findByDoctorAndDateOrderByScheduleSession(
            Doctor doctor,
            LocalDate date
    );

    List<DoctorSchedule> findByRoomAndScheduleSessionAndDeletedIsFalse(
            Room room,
            ScheduleSession scheduleSession
    );

    List<DoctorSchedule> findByRoomAndScheduleSessionAndScheduleTypeAndDeletedIsFalse(
            Room room,
            ScheduleSession scheduleSession,
            ScheduleType scheduleType
    );

    List<DoctorSchedule> findByMedicalService_Department_DepartmentIdAndDateAndDeletedIsFalse(
            int departmentId,
            LocalDate date
    );

    // The session is stored as text, so ORDER BY scheduleSession would put AFTERNOON before MORNING.
    // This puts the sessions in enum order: MORNING, AFTERNOON, EVENING, NIGHT.
    String SESSION_ORDER = "CASE ds.scheduleSession " +
            "WHEN com.Hospital.api.modules.schedule.constant.ScheduleSession.MORNING THEN 0 " +
            "WHEN com.Hospital.api.modules.schedule.constant.ScheduleSession.AFTERNOON THEN 1 " +
            "WHEN com.Hospital.api.modules.schedule.constant.ScheduleSession.EVENING THEN 2 " +
            "ELSE 3 END";

    @Query("SELECT ds FROM DoctorSchedule ds " +
            "WHERE ds.doctor = :doctor AND ds.date = :date AND ds.deleted = false " +
            "ORDER BY " + SESSION_ORDER)
    List<DoctorSchedule> findByDoctorAndDateAndDeletedIsFalseOrderByScheduleSessionAsc(
            @Param("doctor") Doctor doctor,
            @Param("date") LocalDate date);

    @Query("SELECT ds FROM DoctorSchedule ds " +
            "WHERE ds.doctor = :doctor AND ds.date BETWEEN :startDate AND :endDate AND ds.deleted = false " +
            "ORDER BY ds.date ASC, " + SESSION_ORDER)
    List<DoctorSchedule> findByDoctorAndDateBetweenAndDeletedIsFalseOrderByDateAscScheduleSessionAsc(
            @Param("doctor") Doctor doctor,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    // Not paginated, so fetching the timeSlots collection here is safe and avoids one query per schedule.
    @Query("SELECT ds FROM DoctorSchedule ds " +
            "LEFT JOIN FETCH ds.timeSlots " +
            "LEFT JOIN FETCH ds.room " +
            "LEFT JOIN FETCH ds.medicalService " +
            "WHERE ds.doctor.staffId IN :doctorIds " +
            "AND ds.date > :today " +
            "AND ds.deleted = false " +
            "AND ds.scheduleType = :examinationType " +
            "ORDER BY ds.date ASC, " + SESSION_ORDER
    )
    List<DoctorSchedule> findValidSchedulesForBooking(
            @Param("doctorIds") Collection<UUID> doctorIds,
            @Param("today") LocalDate today,
            @Param("examinationType") ScheduleType examinationType);

    @Query("SELECT ds FROM DoctorSchedule ds " +
            "WHERE ds.doctor = :doctor AND ds.date BETWEEN :startDate AND :endDate AND ds.deleted = false " +
            "AND ds.scheduleType = :scheduleType " +
            "ORDER BY ds.date ASC, " + SESSION_ORDER)
    List<DoctorSchedule> findByDoctorAndDateBetweenAndDeletedIsFalseAndScheduleTypeOrderByDateAscScheduleSessionAsc(
            @Param("doctor") Doctor doctor,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            @Param("scheduleType") ScheduleType scheduleType
    );
}