package com.Hospital.api.services;

import com.Hospital.api.constant.RoomType;
import com.Hospital.api.dto.request.admin.CreateRoomRequest;
import com.Hospital.api.dto.response.admin.FilteredRoomsResponse;
import com.Hospital.api.dto.response.admin.RoomResponse;
import com.Hospital.api.dto.response.doctor.PaginationRoomsResponse;
import com.Hospital.api.dto.response.nurse.RoomStatisticResponse;
import com.Hospital.api.dto.response.nurse.TreatmentRoomDetailsResponse;
import com.Hospital.api.entity.Room;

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
