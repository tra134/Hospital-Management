package com.Hospital.api.modules.organization.service;

import com.Hospital.api.modules.organization.constant.RoomType;
import com.Hospital.api.modules.organization.dto.request.CreateRoomRequest;
import com.Hospital.api.modules.organization.dto.response.FilteredRoomsResponse;
import com.Hospital.api.modules.organization.dto.response.RoomResponse;
import com.Hospital.api.modules.organization.dto.response.PaginationRoomsResponse;
import com.Hospital.api.modules.inpatient.dto.response.RoomStatisticResponse;
import com.Hospital.api.modules.inpatient.dto.response.TreatmentRoomDetailsResponse;
import com.Hospital.api.modules.organization.entity.Room;

import java.util.List;
import java.util.Map;

public interface IRoomServices {
    RoomResponse createRoom(CreateRoomRequest request);

    RoomResponse updateRoom(int roomId,
                            CreateRoomRequest request);

    boolean deleteRoom(int roomId);

    RoomResponse restoreRoom(int roomId);

    FilteredRoomsResponse getPaginationFilteredRooms(
            String authorization,
            int page,
            int limit,
            List<RoomType> roomTypes,
            List<Boolean> statuses);

    List<RoomResponse> getAllRoomsDeleted();

    RoomResponse getRoomById(int roomId);

    Room findRoomById(int roomId);

    /** Same as {@link #findRoomById} but takes a row lock; call inside a transaction. */
    Room findRoomByIdForUpdate(int roomId);

    List<RoomResponse> getExaminationRoomsDepartment(String authorization);

    List<RoomResponse> getTreatmentRoomsDepartment(String authorization);

    PaginationRoomsResponse getPaginationExaminationRooms(
            String authorization,
            int page,
            int limit);

    PaginationRoomsResponse getPaginationTreatmentRooms(
            String authorization,
            int page,
            int limit);

    List<RoomType> getRoomTypes();

    List<Room> getRoomsByType(List<RoomType> roomTypes);

    void saveRoom(Room room);

    Map<String, RoomStatisticResponse> getRoomStatistic(String authorization);

    List<TreatmentRoomDetailsResponse> getTreatmentRoomDetails(
            String authorization,
            RoomType roomType);

    void resetLaboratoryRoom();
}
