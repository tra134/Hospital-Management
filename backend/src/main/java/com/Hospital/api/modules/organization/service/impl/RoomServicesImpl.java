package com.Hospital.api.modules.organization.service.impl;

import com.Hospital.api.modules.organization.entity.Department;
import com.Hospital.api.modules.staff.entity.Doctor;
import com.Hospital.api.modules.organization.entity.MedicalService;
import com.Hospital.api.modules.examination.entity.MedicalTest;
import com.Hospital.api.modules.staff.entity.Nurse;
import com.Hospital.api.modules.organization.entity.Room;
import com.Hospital.api.modules.organization.constant.RoomType;
import com.Hospital.api.modules.organization.constant.ServiceType;
import com.Hospital.api.modules.organization.dto.request.CreateRoomRequest;
import com.Hospital.api.modules.organization.dto.response.FilteredRoomsResponse;
import com.Hospital.api.modules.organization.dto.response.RoomResponse;
import com.Hospital.api.modules.organization.dto.response.PaginationRoomsResponse;
import com.Hospital.api.modules.inpatient.dto.response.RoomStatisticResponse;
import com.Hospital.api.modules.inpatient.dto.response.TreatmentRoomDetailsResponse;
import com.Hospital.api.common.exception.BadRequestException;
import com.Hospital.api.common.exception.NotFoundException;
import com.Hospital.api.modules.organization.repository.MedicalServiceRepository;
import com.Hospital.api.modules.organization.repository.RoomRepository;
import com.Hospital.api.modules.organization.service.IDepartmentServices;
import com.Hospital.api.modules.staff.service.IDoctorServices;
import com.Hospital.api.modules.staff.service.INurseServices;
import com.Hospital.api.modules.organization.service.IRoomServices;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.*;

@Slf4j
@Service
public class RoomServicesImpl implements IRoomServices {

    private final RoomRepository roomRepository;
    private final MedicalServiceRepository medicalServiceRepository;
    private final IDepartmentServices departmentServices;
    private final IDoctorServices doctorServices;
    private final INurseServices nurseServices;

    public RoomServicesImpl(RoomRepository roomRepository,
                            IDepartmentServices departmentServices,
                            MedicalServiceRepository medicalServiceRepository,
                            IDoctorServices doctorServices,
                            INurseServices nurseServices
    ) {
        this.roomRepository = roomRepository;
        this.departmentServices = departmentServices;
        this.medicalServiceRepository = medicalServiceRepository;
        this.doctorServices = doctorServices;
        this.nurseServices = nurseServices;
    }

    @Override
    public RoomResponse createRoom(CreateRoomRequest request) {
        boolean isLaboratoryRoom = request.roomType() == RoomType.LABORATORY_ROOM_ADMISSION
                || request.roomType() == RoomType.LABORATORY_ROOM_NORMAL;
        boolean isTreatmentRoom = request.roomType() == RoomType.TREATMENT_ROOM_STANDARD
                || request.roomType() == RoomType.TREATMENT_ROOM_VIP;

        Department department = null;
        if (request.departmentId() != null && !isLaboratoryRoom) {
            department = departmentServices.getDepartmentById(request.departmentId());
        }

        MedicalService medicalService = isLaboratoryRoom
                ? getMedicalTestService(request.medicalServiceId())
                : null;

        int capacity = 0;
        if (isTreatmentRoom) {
            if (request.capacity() == null || request.capacity() < 1) {
                throw new BadRequestException("Capacity must be greater than 0");
            }
            capacity = request.capacity();
        }

        Room room = new Room();
        room.setRoomName(request.roomName());
        room.setDescription(request.description());
        room.setDepartment(department);
        room.setRoomType(request.roomType());
        room.setMedicalService(medicalService);
        room.setCapacity(capacity);
        room.setDeleted(false);

        return RoomResponse.from(roomRepository.save(room));
    }

    @Override
    public RoomResponse updateRoom(int roomId,
                                   CreateRoomRequest request) {
        Room room = roomRepository.findById(roomId)
                .filter(r -> !r.isDeleted())
                .orElseThrow(() -> new NotFoundException("Room not found"));

        RoomType roomType = request.roomType() == null ? room.getRoomType() : request.roomType();
        boolean isLabRoom = roomType == RoomType.LABORATORY_ROOM_ADMISSION
                || roomType == RoomType.LABORATORY_ROOM_NORMAL;
        boolean isTreatmentRoom = roomType == RoomType.TREATMENT_ROOM_STANDARD
                || roomType == RoomType.TREATMENT_ROOM_VIP;

        if (request.roomName() != null) {
            room.setRoomName(request.roomName());
        }
        if (request.description() != null) {
            room.setDescription(request.description());
        }

        if (isLabRoom) {
            if (request.medicalServiceId() != null) {
                room.setMedicalService(getMedicalTestService(request.medicalServiceId()));
            }
        } else if (request.departmentId() != null) {
            room.setDepartment(departmentServices.getDepartmentById(request.departmentId()));
        }

        if (isTreatmentRoom && request.capacity() != null) {
            if (request.capacity() < 1) {
                throw new BadRequestException("Capacity must be greater than 0");
            }
            room.setCapacity(request.capacity());
        }

        room.setRoomType(roomType);

        return RoomResponse.from(roomRepository.save(room));
    }

    private MedicalService getMedicalTestService(Integer medicalServiceId) {
        if (medicalServiceId == null) {
            throw new BadRequestException("Medical service id is required");
        }
        MedicalService medicalService = medicalServiceRepository.findById(medicalServiceId)
                .filter(service -> !service.isDeleted())
                .orElseThrow(() -> new NotFoundException("Medical service not found"));

        if (medicalService.getServiceType() != ServiceType.MedicalTest) {
            throw new BadRequestException("Medical service is not medical test");
        }
        return medicalService;
    }

    @Override
    public boolean deleteRoom(int roomId) {
        Room room = roomRepository.findById(roomId)
                .filter(r -> !r.isDeleted())
                .orElseThrow(() -> new NotFoundException("Room not found"));

        room.setDeleted(true);
        roomRepository.save(room);
        return true;
    }

    @Override
    public RoomResponse restoreRoom(int roomId) {
        Room room = roomRepository.findById(roomId)
                .filter(Room::isDeleted)
                .orElseThrow(() -> new NotFoundException("Room not found"));

        room.setDeleted(false);
        return RoomResponse.from(roomRepository.save(room));
    }

    @Override
    public FilteredRoomsResponse getPaginationFilteredRooms(
            String search,
            int page,
            int limit,
            List<RoomType> roomTypes,
            List<Boolean> statuses
    ) {
        if (roomTypes == null || roomTypes.isEmpty()) {
            roomTypes = List.of(RoomType.values());
        }
        if (statuses == null || statuses.isEmpty()) {
            statuses = List.of(true, false);
        }

        Pageable pageable = PageRequest.of(page, limit);
        Page<Room> roomPage = roomRepository
                .findByRoomNameContainingAndRoomTypeInAndDeletedInOrderByRoomName(search, roomTypes, statuses,
                        pageable);

        List<RoomResponse> response = roomPage.getContent().stream()
                .map(RoomResponse::from)
                .toList();

        return new FilteredRoomsResponse(response, (int) roomPage.getTotalElements(), page, limit);
    }

    @Override
    public List<RoomResponse> getAllRoomsDeleted() {
        return roomRepository.findAllByOrderByDeletedAscRoomNameAsc().stream()
                .map(RoomResponse::from)
                .toList();
    }

    @Override
    public RoomResponse getRoomById(int roomId) {
        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new NotFoundException("Room not found"));
        return RoomResponse.from(room);
    }

    @Override
    public Room findRoomById(int roomId) {
        return roomRepository.findById(roomId).orElseThrow(() -> new NotFoundException("Room not found"));
    }

    @Override
    public Room findRoomByIdForUpdate(int roomId) {
        return roomRepository.findByIdForUpdate(roomId).orElseThrow(() -> new NotFoundException("Room not found"));
    }

    @Override
    public List<RoomResponse> getExaminationRoomsDepartment(String authorization) {
        Doctor headDoctor = requireHeadDoctor(authorization);
        return roomRepository
                .findByDepartmentAndRoomTypeAndDeletedIsFalse(headDoctor.getDepartment(), RoomType.EXAMINATION_ROOM)
                .stream()
                .map(RoomResponse::from)
                .toList();
    }

    @Override
    public List<RoomResponse> getTreatmentRoomsDepartment(String authorization) {
        Doctor headDoctor = requireHeadDoctor(authorization);
        List<RoomType> roomTypes = Arrays.asList(RoomType.TREATMENT_ROOM_STANDARD, RoomType.TREATMENT_ROOM_VIP);
        return roomRepository
                .findByDepartmentAndRoomTypeInAndDeletedIsFalse(headDoctor.getDepartment(), roomTypes)
                .stream()
                .map(RoomResponse::from)
                .toList();
    }

    @Override
    public PaginationRoomsResponse getPaginationExaminationRooms(String authorization,
                                                                 int page,
                                                                 int limit) {
        Doctor headDoctor = requireHeadDoctor(authorization);
        Department department = headDoctor.getDepartment();

        Pageable pageable = PageRequest.of(page, limit);
        Page<Room> roomPage = roomRepository.findByDepartmentAndRoomTypeInAndDeletedIsFalseOrderByRoomName(
                department, List.of(RoomType.EXAMINATION_ROOM), pageable
        );

        List<RoomResponse> response = roomPage.getContent().stream().map(RoomResponse::from).toList();

        return new PaginationRoomsResponse(
                response,
                roomRepository.countByDepartmentAndRoomTypeInAndDeletedIsFalse(department,
                        List.of(RoomType.EXAMINATION_ROOM)),
                page,
                limit,
                !response.isEmpty()
        );
    }

    @Override
    public PaginationRoomsResponse getPaginationTreatmentRooms(String authorization,
                                                               int page,
                                                               int limit) {
        Doctor headDoctor = requireHeadDoctor(authorization);
        Department department = headDoctor.getDepartment();
        List<RoomType> treatmentTypes = Arrays.asList(RoomType.TREATMENT_ROOM_STANDARD, RoomType.TREATMENT_ROOM_VIP);

        Pageable pageable = PageRequest.of(page, limit);
        Page<Room> roomPage = roomRepository
                .findByDepartmentAndRoomTypeInAndDeletedIsFalseOrderByRoomName(department, treatmentTypes, pageable);

        long numberOfExaminationRooms = roomRepository
                .countByDepartmentAndRoomTypeInAndDeletedIsFalse(department, List.of(RoomType.EXAMINATION_ROOM));

        List<RoomResponse> response = roomPage.getContent().stream().map(RoomResponse::from).toList();

        return new PaginationRoomsResponse(
                response,
                roomRepository.countByDepartmentAndRoomTypeInAndDeletedIsFalse(department, treatmentTypes),
                page,
                limit,
                numberOfExaminationRooms != 0
        );
    }

    private Doctor requireHeadDoctor(String authorization) {
        Doctor headDoctor = doctorServices.getDoctorByToken(authorization);
        if (!headDoctor.isHeadOfDepartment()) {
            throw new NotFoundException("You are not head of department");
        }
        return headDoctor;
    }

    @Override
    public List<RoomType> getRoomTypes() {
        return List.of(RoomType.values());
    }

    @Override
    public List<Room> getRoomsByType(List<RoomType> roomTypes) {
        return roomRepository.findByRoomTypeInAndDeletedIsFalse(roomTypes);
    }

    @Override
    public void saveRoom(Room room) {
        roomRepository.save(room);
    }

    @Override
    public Map<String, RoomStatisticResponse> getRoomStatistic(String authorization) {
        Nurse nurse = nurseServices.getNurseByToken(authorization);
        Department department = nurse.getDepartment();
        if (department == null) {
            throw new NotFoundException("Nurse does not belong to any department");
        }

        List<RoomType> roomTypes = List.of(RoomType.TREATMENT_ROOM_STANDARD, RoomType.TREATMENT_ROOM_VIP);
        List<Object[]> roomStatistics = roomRepository.getRoomStatistic(department, roomTypes);

        Map<String, RoomStatisticResponse> responses = new HashMap<>();
        for (Object[] statistic : roomStatistics) {
            RoomType roomType = (RoomType) statistic[0];
            RoomStatisticResponse response = new RoomStatisticResponse(
                    roomType,
                    (long) statistic[1],
                    (long) statistic[2],
                    (long) statistic[3]
            );
            responses.put(roomType.name().toLowerCase(), response);
        }

        return responses;
    }

    @Override
    public List<TreatmentRoomDetailsResponse> getTreatmentRoomDetails(String authorization,
                                                                      RoomType roomType) {
        if (roomType != RoomType.TREATMENT_ROOM_STANDARD && roomType != RoomType.TREATMENT_ROOM_VIP) {
            throw new BadRequestException("Room type is not treatment room");
        }

        Nurse nurse = nurseServices.getNurseByToken(authorization);
        Department department = nurse.getDepartment();
        if (department == null) {
            throw new NotFoundException("Nurse does not belong to any department");
        }

        return roomRepository.findByDepartmentAndRoomTypeAndDeletedIsFalse(department, roomType).stream()
                .map(TreatmentRoomDetailsResponse::from)
                .toList();
    }

    @Override
    public void resetLaboratoryRoom() {
        log.info("Resetting laboratory room queue numbers");
        List<Room> rooms = roomRepository.findByRoomTypeInAndDeletedIsFalse(
                List.of(RoomType.LABORATORY_ROOM_ADMISSION, RoomType.LABORATORY_ROOM_NORMAL)
        );
        for (Room room : rooms) {
            room.setMedicalTestQueueNumber(0);
            room.setMedicalTestQueueNumberMax(0);
        }
        roomRepository.saveAll(rooms);
    }
}