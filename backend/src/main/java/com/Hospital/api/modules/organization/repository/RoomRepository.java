package com.Hospital.api.modules.organization.repository;

import com.Hospital.api.modules.organization.constant.RoomType;
import com.Hospital.api.modules.organization.entity.Department;
import com.Hospital.api.modules.organization.entity.MedicalService;
import com.Hospital.api.modules.organization.entity.Room;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface RoomRepository extends JpaRepository<Room, Integer> {

    // Orders by queue MAX, not current load — confirm this actually picks the
    // least-busy room. Consider ordering by (medicalTestQueueNumberMax - medicalTestQueueNumber)
    // if the goal is "shortest current wait" rather than "fewest patients processed today".
    @Query("SELECT r FROM Room r " +
            "WHERE r.medicalService = :medicalService " +
            "AND r.roomType = :roomType " +
            "AND r.deleted = false " +
            "ORDER BY r.medicalTestQueueNumberMax ASC")
    Page<Room> findLaboratoryRoom(
            @Param("medicalService") MedicalService medicalService,
            @Param("roomType") RoomType roomType,
            Pageable pageable
    );

    // Row lock for read-modify-write of beingUsed and the lab queue counters. Needs a transaction.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM Room r WHERE r.roomId = :roomId")
    Optional<Room> findByIdForUpdate(@Param("roomId") int roomId);

    Optional<Room> findRoomByRoomIdAndDepartmentAndDeletedIsFalse(int roomId,
                                                                  Department department);

    Page<Room> findByDepartmentAndRoomTypeInAndDeletedIsFalseOrderByRoomName(
            Department department,
            List<RoomType> roomTypes,
            Pageable pageable
    );

    List<Room> findByDepartmentAndRoomTypeAndDeletedIsFalse(Department department,
                                                            RoomType roomType);

    List<Room> findByDepartmentAndRoomTypeInAndDeletedIsFalse(Department department,
                                                              List<RoomType> roomType);

    long countByDepartmentAndRoomTypeInAndDeletedIsFalse(Department department,
                                                         List<RoomType> roomTypes);

    List<Room> findAllByOrderByDeletedAscRoomNameAsc();

    Page<Room> findByRoomNameContainingAndRoomTypeInAndDeletedInOrderByRoomName(
            String roomName,
            Collection<RoomType> roomType,
            Collection<Boolean> deleted,
            Pageable pageable
    );

    List<Room> findByRoomTypeInAndDeletedIsFalse(List<RoomType> roomType);

    @Query("SELECT r.roomType, COUNT(r), SUM(r.capacity), SUM(r.beingUsed) " +
            "FROM Room r " +
            "WHERE r.department = :department " +
            "AND r.deleted = false " +
            "AND r.roomType IN :roomTypes " +
            "GROUP BY r.roomType"
    )
    List<Object[]> getRoomStatistic(
            @Param("department") Department department,
            @Param("roomTypes") Collection<RoomType> roomTypes
    );
}