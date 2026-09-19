package com.Hospital.api.services.impl;

import com.Hospital.api.constant.RoomType;
import com.Hospital.api.dto.request.admin.CreateRoomRequest;
import com.Hospital.api.dto.response.admin.FilteredRoomsResponse;
import com.Hospital.api.dto.response.admin.RoomResponse;
import com.Hospital.api.dto.response.doctor.PaginationRoomsResponse;
import com.Hospital.api.dto.response.nurse.RoomStatisticResponse;
import com.Hospital.api.dto.response.nurse.TreatmentRoomDetailsResponse;
import com.Hospital.api.entity.Room;
import com.Hospital.api.repository.RoomRepository;
import com.Hospital.api.services.IRoomServices;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class RoomServicesImpl implements IRoomServices {
    private final RoomRepository roomRepository;

    public RoomServicesImpl(RoomRepository roomRepository) {
        this.roomRepository = roomRepository;
    }

    @Override
    public RoomResponse createRoom(CreateRoomRequest request) {
        throw new UnsupportedOperationException("TODO: implement");
    }

    @Override
    public RoomResponse updateRoom(int roomId, CreateRoomRequest request) {
        throw new UnsupportedOperationException("TODO: implement");
    }

    @Override
    public boolean deleteRoom(int roomId) {
        throw new UnsupportedOperationException("TODO: implement");
    }

    @Override
    public RoomResponse restoreRoom(int roomId) {
        throw new UnsupportedOperationException("TODO: implement");
    }

    @Override
    public FilteredRoomsResponse getPaginationFilteredRooms(
            String authorization, int page, int limit,
            List<RoomType> roomTypes, List<Boolean> statuses) {
        throw new UnsupportedOperationException("TODO: implement");
    }

    @Override
    public List<RoomResponse> getAllRoomsDeleted() {
        throw new UnsupportedOperationException("TODO: implement");
    }

    @Override
    public RoomResponse getRoomById(int roomId) {
        throw new UnsupportedOperationException("TODO: implement");
    }

    @Override
    public Room findRoomById(int roomId) {
        throw new UnsupportedOperationException("TODO: implement");
    }

    @Override
    public List<Room> getExaminationRoomsDepartment(String authorization) {
        throw new UnsupportedOperationException("TODO: implement");
    }

    @Override
    public List<Room> getTreatmentRoomsDepartment(String authorization) {
        throw new UnsupportedOperationException("TODO: implement");
    }

    @Override
    public PaginationRoomsResponse getPaginationExaminationRooms(
            String authorization, int page, int limit) {
        throw new UnsupportedOperationException("TODO: implement");
    }

    @Override
    public PaginationRoomsResponse getPaginationTreatmentRooms(
            String authorization, int page, int limit) {
        throw new UnsupportedOperationException("TODO: implement");
    }

    @Override
    public List<RoomType> getRoomTypes() {
        return Arrays.asList(RoomType.values());
    }

    @Override
    public List<Room> getRoomsByType(List<RoomType> roomTypes) {
        throw new UnsupportedOperationException("TODO: implement");
    }

    @Override
    public void saveRoom(Room room) {
        roomRepository.save(room);
    }

    @Override
    public Map<String, RoomStatisticResponse> getRoomStatistic(String authorization) {
        throw new UnsupportedOperationException("TODO: implement");
    }

    @Override
    public List<TreatmentRoomDetailsResponse> getTreatmentRoomDetails(
            String authorization, RoomType roomType) {
        throw new UnsupportedOperationException("TODO: implement");
    }

    @Override
    public void resetLaboratoryRoom() {
        throw new UnsupportedOperationException("TODO: implement");
    }
}
