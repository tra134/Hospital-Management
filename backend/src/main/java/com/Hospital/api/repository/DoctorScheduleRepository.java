package com.Hospital.api.repository;

import com.Hospital.api.constant.ScheduleSession;
import com.Hospital.api.constant.ScheduleType;
import com.Hospital.api.entity.Doctor;
import com.Hospital.api.entity.DoctorSchedule;
import com.Hospital.api.entity.Room;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface DoctorScheduleRepository extends JpaRepository<DoctorSchedule, UUID> {

    Optional<DoctorSchedule> findByRoomAndDateAndScheduleSessionAndDeletedIsFalse(
            Room room,
            Date date,
            ScheduleSession scheduleSession
    );

    DoctorSchedule findByRoomAndScheduleSessionAndDateBetweenAndDeletedIsFalse(
            Room room,
            ScheduleSession scheduleSession,
            Date startDate,
            Date endDate
    );

    List<DoctorSchedule> findByRoomAndDateOrderByScheduleSession(
            Room room,
            Date date
    );

    Optional<DoctorSchedule> findByDoctorAndDateAndScheduleSessionAndDeletedIsFalse(
            Doctor doctor,
            Date date,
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
            Date date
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
            Date date
    );

    List<DoctorSchedule> findByMedicalService_Department_DepartmentIdAndDateAndDeletedIsFalse(
            int departmentId,
            Date date
    );

    List<DoctorSchedule> findByDoctorAndDateAndDeletedIsFalse(Doctor doctor, Date date);

    List<DoctorSchedule> findByDateBetween(Date startDate, Date endDate);

    List<DoctorSchedule> findByDoctorAndDateAndDeletedIsFalseOrderByScheduleSessionAsc(Doctor doctor, Date date);

    List<DoctorSchedule> findByDoctorAndDateBetweenAndDeletedIsFalseOrderByDateAscScheduleSessionAsc(
            Doctor doctor, Date startDate, Date endDate
    );

    @Query("SELECT ds FROM DoctorSchedule ds " +
            "WHERE ds.doctor = :doctor " +
            "AND ds.date > :today " +
            "AND ds.deleted = false " +
            "AND ds.scheduleType = :examinationType " +
            "ORDER BY ds.date ASC , ds.scheduleSession ASC"
    )

    List<DoctorSchedule> findValidSchedulesForBooking(
            @Param("doctor") Doctor doctor,
            @Param("today") Date today,
            @Param("examinationType") ScheduleType examinationType) ;


    List<DoctorSchedule> findByDoctorAndDateBetweenAndDeletedIsFalseAndScheduleTypeOrderByDateAscScheduleSessionAsc(
            Doctor doctor, Date startDate, Date endDate, ScheduleType scheduleType
    );
}