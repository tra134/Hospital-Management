package com.Hospital.api.modules.schedule.repository;

import com.Hospital.api.modules.organization.entity.Department;
import com.Hospital.api.modules.schedule.entity.DoctorSchedule;
import com.Hospital.api.modules.staff.entity.Nurse;
import com.Hospital.api.modules.schedule.entity.NurseSchedule;
import com.Hospital.api.modules.organization.entity.Room;
import java.time.LocalDate;
import com.Hospital.api.modules.schedule.constant.ScheduleSession;
import com.Hospital.api.modules.schedule.constant.ScheduleType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.*;

@Repository
public interface NurseScheduleRepository extends JpaRepository<NurseSchedule, UUID> {

    @Query("SELECT ns FROM NurseSchedule ns " +
            "WHERE ns.nurse = :nurse " +
            "AND ns.dayOfWeek = :dayOfWeek " +
            "AND ns.scheduleSession = :scheduleSession " +
            "AND ns.scheduleType = :scheduleType " +
            "AND ns.deleted = false"
    )
    Optional<NurseSchedule> findAvailableNurseSchedule(
            @Param("nurse") Nurse nurse,
            @Param("dayOfWeek") int dayOfWeek,
            @Param("scheduleSession") ScheduleSession scheduleSession,
            @Param("scheduleType") ScheduleType scheduleType
    );

    @Query("SELECT ns FROM NurseSchedule ns " +
            "WHERE ns.room = :room " +
            "AND ns.dayOfWeek = :dayOfWeek " +
            "AND ns.scheduleSession = :scheduleSession " +
            "AND ns.scheduleType = :scheduleType " +
            "AND ns.deleted = false"
    )
    Optional<NurseSchedule> findAvailableRoomSchedule(
            @Param("room") Room room,
            @Param("dayOfWeek") int dayOfWeek,
            @Param("scheduleSession") ScheduleSession scheduleSession,
            @Param("scheduleType") ScheduleType scheduleType
    );

    @Query("SELECT ns FROM NurseSchedule ns " +
            "WHERE ns.room = :room " +
            "AND ns.nurse = :nurse " +
            "AND ns.scheduleSession = :scheduleSession " +
            "AND ns.scheduleType = :scheduleType " +
            "AND ns.date = :date " +
            "AND ns.deleted = false"
    )
    Optional<NurseSchedule> findInpatientAlreadyScheduled(
            @Param("room") Room room,
            @Param("date") LocalDate date,
            @Param("nurse") Nurse nurse,
            @Param("scheduleSession") ScheduleSession scheduleSession,
            @Param("scheduleType") ScheduleType scheduleType
    );

    @Query("SELECT ns FROM NurseSchedule ns " +
            "WHERE ns.room = :room " +
            "AND ns.nurse = :nurse " +
            "AND EXTRACT(MONTH FROM ns.date) = :month " +
            "AND EXTRACT(YEAR FROM ns.date) = :year " +
            "AND ns.scheduleSession = :scheduleSession " +
            "AND ns.scheduleType = :scheduleType " +
            "AND ns.deleted = false"
    )
    List<NurseSchedule> findInpatientScheduleAlreadyScheduled(
            @Param("room") Room room,
            @Param("nurse") Nurse nurse,
            @Param("month") int month,
            @Param("year") int year,
            @Param("scheduleSession") ScheduleSession scheduleSession,
            @Param("scheduleType") ScheduleType scheduleType
    );

    @Query("SELECT ns FROM NurseSchedule ns " +
            "WHERE ns.room = :room " +
            "AND ns.nurse.fullName LIKE %:name% " +
            "AND ns.scheduleSession IN :scheduleSessions " +
            "AND ns.date BETWEEN :startDate AND :endDate " +
            "AND ns.scheduleType = :scheduleType " +
            "AND ns.deleted = false"
    )
    List<NurseSchedule> findInpatientScheduleByWeek(
            @Param("room") Room room,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            @Param("scheduleType") ScheduleType scheduleType,
            @Param("name") String name,
            @Param("scheduleSessions") List<ScheduleSession> scheduleSessions
    );

    @Query("SELECT ns FROM NurseSchedule ns " +
            "WHERE ns.nurse = :nurse " +
            "AND EXTRACT(MONTH FROM ns.date) = :month " +
            "AND EXTRACT(YEAR FROM ns.date) = :year " +
            "AND ns.scheduleType = :scheduleType " +
            "AND ns.deleted = false"
    )
    List<NurseSchedule> findInpatientNurseSchedule(
            @Param("nurse") Nurse nurse,
            @Param("month") int month,
            @Param("year") int year,
            @Param("scheduleType") ScheduleType scheduleType
    );

    @Query("SELECT ds FROM NurseSchedule ns " +
            "JOIN DoctorSchedule ds ON ns.scheduleSession = ds.scheduleSession AND ns.room = ds.room " +
            "WHERE ns.nurse = :nurse " +
            "AND ds.date = :date " +
            "AND ds.deleted = false " +
            "AND ns.scheduleType = :scheduleType " +
            "AND ns.deleted = false"
    )
    List<DoctorSchedule> findTodayExaminationSchedules(
            @Param("nurse") Nurse nurse,
            @Param("date") LocalDate date,
            @Param("scheduleType") ScheduleType scheduleType
    );

    Optional<NurseSchedule> findByNurseScheduleId(UUID nurseScheduleId);

    List<NurseSchedule> findByNurseScheduleIdInAndNurse_DepartmentAndScheduleTypeAndDateGreaterThanEqual(
            Collection<UUID> nurseScheduleId,
            Department department,
            ScheduleType scheduleType,
            LocalDate date
    );

    List<NurseSchedule> findByNurseAndDateAndScheduleTypeAndDeletedIsFalse(
            Nurse nurse,
            LocalDate date,
            ScheduleType scheduleType
    );

    List<NurseSchedule> findByRoomAndScheduleTypeAndDeletedIsFalse(Room room,
                                                                   ScheduleType scheduleType);
}