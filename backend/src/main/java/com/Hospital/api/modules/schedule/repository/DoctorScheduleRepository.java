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

    List<DoctorSchedule> findByRoomAndDateAndDeletedIsFalse(
            Room room,
            LocalDate date
    );

    List<DoctorSchedule> findByMedicalService_Department_DepartmentIdAndDateAndDeletedIsFalse(
            int departmentId,
            LocalDate date
    );

    List<DoctorSchedule> findByDoctorAndDateAndDeletedIsFalse(Doctor doctor,
                                                              LocalDate date);

    List<DoctorSchedule> findByDateBetween(LocalDate startDate,
                                           LocalDate endDate);

    List<DoctorSchedule> findByDoctorAndDateAndDeletedIsFalseOrderByScheduleSessionAsc(Doctor doctor,
                                                                                       LocalDate date);

    List<DoctorSchedule> findByDoctorAndDateBetweenAndDeletedIsFalseOrderByDateAscScheduleSessionAsc(
            Doctor doctor,
            LocalDate startDate,
            LocalDate endDate
    );

    @Query("SELECT ds FROM DoctorSchedule ds " +
            "WHERE ds.doctor = :doctor " +
            "AND ds.date > :today " +
            "AND ds.deleted = false " +
            "AND ds.scheduleType = :examinationType " +
            "ORDER BY ds.date ASC, ds.scheduleSession ASC"
    )
    List<DoctorSchedule> findValidSchedulesForBooking(
            @Param("doctor") Doctor doctor,
            @Param("today") LocalDate today,
            @Param("examinationType") ScheduleType examinationType);

    List<DoctorSchedule> findByDoctorAndDateBetweenAndDeletedIsFalseAndScheduleTypeOrderByDateAscScheduleSessionAsc(
            Doctor doctor,
            LocalDate startDate,
            LocalDate endDate,
            ScheduleType scheduleType
    );
}