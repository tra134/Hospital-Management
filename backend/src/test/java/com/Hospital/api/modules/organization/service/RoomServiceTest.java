package com.Hospital.api.modules.organization.service;

import com.Hospital.api.modules.organization.entity.Department;
import com.Hospital.api.modules.organization.entity.MedicalService;
import com.Hospital.api.modules.examination.entity.MedicalTest;
import com.Hospital.api.modules.staff.entity.Nurse;
import com.Hospital.api.modules.organization.entity.Room;
import com.Hospital.api.modules.organization.constant.RoomType;
import com.Hospital.api.modules.organization.constant.ServiceType;
import com.Hospital.api.modules.organization.dto.request.CreateRoomRequest;
import com.Hospital.api.modules.organization.dto.response.FilteredRoomsResponse;
import com.Hospital.api.modules.organization.dto.response.RoomResponse;
import com.Hospital.api.common.exception.BadRequestException;
import com.Hospital.api.common.exception.NotFoundException;
import com.Hospital.api.modules.organization.repository.MedicalServiceRepository;
import com.Hospital.api.modules.organization.repository.RoomRepository;
import com.Hospital.api.modules.staff.service.IDoctorServices;
import com.Hospital.api.modules.staff.service.INurseServices;
import com.Hospital.api.modules.organization.service.impl.RoomServicesImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RoomServiceTest {

    @Mock
    private RoomRepository roomRepository;

    @Mock
    private MedicalServiceRepository medicalServiceRepository;

    @Mock
    private IDepartmentServices departmentServices;

    @Mock
    private IDoctorServices doctorServices;

    @Mock
    private INurseServices nurseServices;

    @InjectMocks
    private RoomServicesImpl roomServices;

    private Room room;
    private Department department;

    @BeforeEach
    void setUp() {
        department = new Department();
        department.setDepartmentId(1);
        department.setDepartmentName("Cardiology");

        room = new Room();
        room.setRoomId(101);
        room.setRoomName("Room A");
        room.setDescription("Examination room");
        room.setRoomType(RoomType.EXAMINATION_ROOM);
        room.setDepartment(department);
        room.setDeleted(false);
        room.setCapacity(0);
    }

    // ==================== findRoomByIdForUpdate ====================

    @Test
    @DisplayName("findRoomByIdForUpdate reads the room through the row-locking query")
    void findRoomByIdForUpdate_usesLockingQuery() {
        when(roomRepository.findByIdForUpdate(101)).thenReturn(java.util.Optional.of(room));

        assertThat(roomServices.findRoomByIdForUpdate(101)).isSameAs(room);
        verify(roomRepository, never()).findById(101);
    }

    @Test
    @DisplayName("findRoomByIdForUpdate throws NotFound for an unknown room")
    void findRoomByIdForUpdate_unknown() {
        when(roomRepository.findByIdForUpdate(5)).thenReturn(java.util.Optional.empty());

        assertThatThrownBy(() -> roomServices.findRoomByIdForUpdate(5))
                .isInstanceOf(com.Hospital.api.common.exception.NotFoundException.class);
    }

    @Test
    @DisplayName("The repository lock query asks for PESSIMISTIC_WRITE")
    void lockQueryIsPessimistic() throws Exception {
        org.springframework.data.jpa.repository.Lock lock = RoomRepository.class
                .getMethod("findByIdForUpdate", int.class)
                .getAnnotation(org.springframework.data.jpa.repository.Lock.class);

        assertThat(lock.value()).isEqualTo(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);
    }

    // ==================== createRoom ====================

    @Test
    @DisplayName("Create examination room should succeed")
    void createRoom_examinationRoom_success() {
        CreateRoomRequest request = new CreateRoomRequest(
                "Room A", "Examination room", 1, RoomType.EXAMINATION_ROOM, null, 0);

        when(departmentServices.getDepartmentById(1)).thenReturn(department);
        when(roomRepository.save(any(Room.class))).thenAnswer(invocation -> {
            Room r = invocation.getArgument(0);
            r.setRoomId(101);
            return r;
        });

        RoomResponse response = roomServices.createRoom(request);

        assertThat(response).isNotNull();
        assertThat(response.roomName()).isEqualTo("Room A");
        assertThat(response.roomType()).isEqualTo(RoomType.EXAMINATION_ROOM);
        verify(departmentServices).getDepartmentById(1);
        verify(roomRepository).save(any(Room.class));
    }

    @Test
    @DisplayName("Create treatment room with valid capacity should succeed")
    void createRoom_treatmentRoomWithCapacity_success() {
        CreateRoomRequest request = new CreateRoomRequest(
                "Treatment A", "Treatment room", 1, RoomType.TREATMENT_ROOM_STANDARD, null, 5);

        when(departmentServices.getDepartmentById(1)).thenReturn(department);
        when(roomRepository.save(any(Room.class))).thenAnswer(invocation -> {
            Room r = invocation.getArgument(0);
            r.setRoomId(102);
            return r;
        });

        RoomResponse response = roomServices.createRoom(request);

        assertThat(response).isNotNull();
        assertThat(response.roomType()).isEqualTo(RoomType.TREATMENT_ROOM_STANDARD);
        assertThat(response.capacity()).isEqualTo(5);
    }

    @Test
    @DisplayName("Create treatment room without capacity should throw BadRequestException")
    void createRoom_treatmentRoomWithoutCapacity_throwsBadRequest() {
        CreateRoomRequest request = new CreateRoomRequest(
                "Treatment A", "Treatment room", 1, RoomType.TREATMENT_ROOM_STANDARD, null, null);

        when(departmentServices.getDepartmentById(1)).thenReturn(department);

        assertThatThrownBy(() -> roomServices.createRoom(request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Capacity must be greater than 0");

        verify(roomRepository, never()).save(any());
    }

    @Test
    @DisplayName("Create treatment room with zero capacity should throw BadRequestException")
    void createRoom_treatmentRoomZeroCapacity_throwsBadRequest() {
        CreateRoomRequest request = new CreateRoomRequest(
                "Treatment A", "Treatment room", 1, RoomType.TREATMENT_ROOM_STANDARD, null, 0);

        when(departmentServices.getDepartmentById(1)).thenReturn(department);

        assertThatThrownBy(() -> roomServices.createRoom(request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Capacity must be greater than 0");
    }

    @Test
    @DisplayName("Create laboratory room should link medical service")
    void createRoom_laboratoryRoomWithMedicalService_success() {
        MedicalService medicalService = new MedicalService();
        medicalService.setServiceId(10);
        medicalService.setServiceType(ServiceType.MedicalTest);
        medicalService.setDeleted(false);

        CreateRoomRequest request = new CreateRoomRequest(
                "Lab Room", "Lab", null, RoomType.LABORATORY_ROOM_NORMAL, 10, 0);

        when(medicalServiceRepository.findById(10)).thenReturn(Optional.of(medicalService));
        when(roomRepository.save(any(Room.class))).thenAnswer(invocation -> {
            Room r = invocation.getArgument(0);
            r.setRoomId(103);
            return r;
        });

        RoomResponse response = roomServices.createRoom(request);

        assertThat(response).isNotNull();
        assertThat(response.roomType()).isEqualTo(RoomType.LABORATORY_ROOM_NORMAL);
        verify(medicalServiceRepository).findById(10);
        verify(departmentServices, never()).getDepartmentById(anyInt());
    }

    @Test
    @DisplayName("Create lab room with non-test medical service should throw BadRequestException")
    void createRoom_labRoomWithNonTestService_throwsBadRequest() {
        MedicalService medicalService = new MedicalService();
        medicalService.setServiceId(10);
        medicalService.setServiceType(ServiceType.MedicalExamination);
        medicalService.setDeleted(false);

        CreateRoomRequest request = new CreateRoomRequest(
                "Lab Room", "Lab", null, RoomType.LABORATORY_ROOM_NORMAL, 10, 0);

        when(medicalServiceRepository.findById(10)).thenReturn(Optional.of(medicalService));

        assertThatThrownBy(() -> roomServices.createRoom(request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Medical service is not medical test");
    }

    @Test
    @DisplayName("Create lab room with null medical service id should throw BadRequestException")
    void createRoom_labRoomWithNullServiceId_throwsBadRequest() {
        CreateRoomRequest request = new CreateRoomRequest(
                "Lab Room", "Lab", null, RoomType.LABORATORY_ROOM_NORMAL, null, 0);

        assertThatThrownBy(() -> roomServices.createRoom(request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Medical service id is required");
    }

    // ==================== updateRoom ====================

    @Test
    @DisplayName("Update room should succeed")
    void updateRoom_success() {
        Room existingRoom = new Room();
        existingRoom.setRoomId(101);
        existingRoom.setRoomName("Old Name");
        existingRoom.setRoomType(RoomType.EXAMINATION_ROOM);
        existingRoom.setDepartment(department);
        existingRoom.setDeleted(false);

        CreateRoomRequest request = new CreateRoomRequest(
                "New Name", "Updated desc", 1, RoomType.EXAMINATION_ROOM, null, 0);

        when(roomRepository.findById(101)).thenReturn(Optional.of(existingRoom));
        when(departmentServices.getDepartmentById(1)).thenReturn(department);
        when(roomRepository.save(any(Room.class))).thenAnswer(inv -> inv.getArgument(0));

        RoomResponse response = roomServices.updateRoom(101, request);

        assertThat(response.roomName()).isEqualTo("New Name");
        assertThat(response.description()).isEqualTo("Updated desc");
    }

    @Test
    @DisplayName("Update non-existing room should throw NotFoundException")
    void updateRoom_notFound_throwsException() {
        CreateRoomRequest request = new CreateRoomRequest(
                "Room", "desc", 1, RoomType.EXAMINATION_ROOM, null, 0);

        when(roomRepository.findById(999)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> roomServices.updateRoom(999, request))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("Room not found");
    }

    @Test
    @DisplayName("Update deleted room should throw NotFoundException")
    void updateRoom_deletedRoom_throwsException() {
        Room deletedRoom = new Room();
        deletedRoom.setRoomId(101);
        deletedRoom.setDeleted(true);

        CreateRoomRequest request = new CreateRoomRequest(
                "Room", "desc", 1, RoomType.EXAMINATION_ROOM, null, 0);

        when(roomRepository.findById(101)).thenReturn(Optional.of(deletedRoom));

        assertThatThrownBy(() -> roomServices.updateRoom(101, request))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("Room not found");
    }

    @Test
    @DisplayName("Update treatment room capacity should validate capacity")
    void updateRoom_treatmentRoomInvalidCapacity_throwsBadRequest() {
        Room treatmentRoom = new Room();
        treatmentRoom.setRoomId(101);
        treatmentRoom.setRoomType(RoomType.TREATMENT_ROOM_STANDARD);
        treatmentRoom.setDeleted(false);

        CreateRoomRequest request = new CreateRoomRequest(
                "Room", "desc", 1, RoomType.TREATMENT_ROOM_STANDARD, null, 0);

        when(roomRepository.findById(101)).thenReturn(Optional.of(treatmentRoom));

        assertThatThrownBy(() -> roomServices.updateRoom(101, request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Capacity must be greater than 0");
    }

    // ==================== deleteRoom ====================

    @Test
    @DisplayName("Delete room should soft-delete and return true")
    void deleteRoom_success() {
        when(roomRepository.findById(101)).thenReturn(Optional.of(room));
        when(roomRepository.save(any(Room.class))).thenAnswer(inv -> inv.getArgument(0));

        boolean result = roomServices.deleteRoom(101);

        assertThat(result).isTrue();
        assertThat(room.isDeleted()).isTrue();
        verify(roomRepository).save(room);
    }

    @Test
    @DisplayName("Delete non-existing room should throw NotFoundException")
    void deleteRoom_notFound_throwsException() {
        when(roomRepository.findById(999)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> roomServices.deleteRoom(999))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("Room not found");
    }

    @Test
    @DisplayName("Delete already deleted room should throw NotFoundException")
    void deleteRoom_alreadyDeleted_throwsException() {
        room.setDeleted(true);
        when(roomRepository.findById(101)).thenReturn(Optional.of(room));

        assertThatThrownBy(() -> roomServices.deleteRoom(101))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("Room not found");
    }

    // ==================== restoreRoom ====================

    @Test
    @DisplayName("Restore deleted room should succeed")
    void restoreRoom_success() {
        room.setDeleted(true);
        when(roomRepository.findById(101)).thenReturn(Optional.of(room));
        when(roomRepository.save(any(Room.class))).thenAnswer(inv -> inv.getArgument(0));

        RoomResponse response = roomServices.restoreRoom(101);

        assertThat(response).isNotNull();
        assertThat(room.isDeleted()).isFalse();
    }

    @Test
    @DisplayName("Restore non-deleted room should throw NotFoundException")
    void restoreRoom_notDeleted_throwsException() {
        room.setDeleted(false);
        when(roomRepository.findById(101)).thenReturn(Optional.of(room));

        assertThatThrownBy(() -> roomServices.restoreRoom(101))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("Room not found");
    }

    @Test
    @DisplayName("Restore non-existing room should throw NotFoundException")
    void restoreRoom_notFound_throwsException() {
        when(roomRepository.findById(999)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> roomServices.restoreRoom(999))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("Room not found");
    }

    // ==================== getRoomById ====================

    @Test
    @DisplayName("Get room by existing ID should return room")
    void getRoomById_success() {
        when(roomRepository.findById(101)).thenReturn(Optional.of(room));

        RoomResponse response = roomServices.getRoomById(101);

        assertThat(response).isNotNull();
        assertThat(response.roomId()).isEqualTo(101);
        assertThat(response.roomName()).isEqualTo("Room A");
    }

    @Test
    @DisplayName("Get room by non-existing ID should throw NotFoundException")
    void getRoomById_notFound_throwsException() {
        when(roomRepository.findById(999)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> roomServices.getRoomById(999))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("Room not found");
    }

    // ==================== findRoomById ====================

    @Test
    @DisplayName("findRoomById should return Room entity")
    void findRoomById_success() {
        when(roomRepository.findById(101)).thenReturn(Optional.of(room));

        Room found = roomServices.findRoomById(101);

        assertThat(found).isNotNull();
        assertThat(found.getRoomId()).isEqualTo(101);
    }

    @Test
    @DisplayName("findRoomById non-existing should throw NotFoundException")
    void findRoomById_notFound_throwsException() {
        when(roomRepository.findById(999)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> roomServices.findRoomById(999))
                .isInstanceOf(NotFoundException.class);
    }

    // ==================== getPaginationFilteredRooms ====================

    @Test
    @DisplayName("Get paginated filtered rooms should return results")
    void getPaginationFilteredRooms_success() {
        List<Room> rooms = List.of(room);
        Page<Room> page = new PageImpl<>(rooms, PageRequest.of(0, 5), 1);

        when(roomRepository.findByRoomNameContainingAndRoomTypeInAndDeletedInOrderByRoomName(
                anyString(), anyCollection(), anyCollection(), any(Pageable.class)))
                .thenReturn(page);

        FilteredRoomsResponse response = roomServices.getPaginationFilteredRooms(
                "Room", 0, 5, List.of(RoomType.EXAMINATION_ROOM), List.of(false));

        assertThat(response).isNotNull();
        assertThat(response.rooms()).hasSize(1);
        assertThat(response.total()).isEqualTo(1);
    }

    @Test
    @DisplayName("Get paginated rooms with null filters should use defaults")
    void getPaginationFilteredRooms_nullFilters_usesDefaults() {
        Page<Room> emptyPage = new PageImpl<>(List.of(), PageRequest.of(0, 5), 0);

        when(roomRepository.findByRoomNameContainingAndRoomTypeInAndDeletedInOrderByRoomName(
                anyString(), anyCollection(), anyCollection(), any(Pageable.class)))
                .thenReturn(emptyPage);

        FilteredRoomsResponse response = roomServices.getPaginationFilteredRooms(
                "", 0, 5, null, null);

        assertThat(response).isNotNull();
        assertThat(response.rooms()).isEmpty();
    }

    // ==================== getAllRoomsDeleted ====================

    @Test
    @DisplayName("Get all rooms should return list of RoomResponse")
    void getAllRoomsDeleted_success() {
        Room deletedRoom = new Room();
        deletedRoom.setRoomId(102);
        deletedRoom.setRoomName("Deleted Room");
        deletedRoom.setDeleted(true);
        deletedRoom.setRoomType(RoomType.MEETING_ROOM);

        when(roomRepository.findAllByOrderByDeletedAscRoomNameAsc())
                .thenReturn(List.of(room, deletedRoom));

        List<RoomResponse> responses = roomServices.getAllRoomsDeleted();

        assertThat(responses).hasSize(2);
    }

    @Test
    @DisplayName("Get all rooms when none exist should return empty list")
    void getAllRoomsDeleted_empty() {
        when(roomRepository.findAllByOrderByDeletedAscRoomNameAsc())
                .thenReturn(List.of());

        List<RoomResponse> responses = roomServices.getAllRoomsDeleted();

        assertThat(responses).isEmpty();
    }

    // ==================== getRoomTypes ====================

    @Test
    @DisplayName("Get room types should return all enum values")
    void getRoomTypes_success() {
        List<RoomType> types = roomServices.getRoomTypes();

        assertThat(types).hasSize(RoomType.values().length);
        assertThat(types).contains(RoomType.EXAMINATION_ROOM, RoomType.TREATMENT_ROOM_STANDARD,
                RoomType.TREATMENT_ROOM_VIP, RoomType.LABORATORY_ROOM_NORMAL);
    }

    // ==================== getRoomsByType ====================

    @Test
    @DisplayName("Get rooms by type should return matching rooms")
    void getRoomsByType_success() {
        when(roomRepository.findByRoomTypeInAndDeletedIsFalse(
                List.of(RoomType.EXAMINATION_ROOM)))
                .thenReturn(List.of(room));

        List<Room> rooms = roomServices.getRoomsByType(List.of(RoomType.EXAMINATION_ROOM));

        assertThat(rooms).hasSize(1);
        verify(roomRepository).findByRoomTypeInAndDeletedIsFalse(List.of(RoomType.EXAMINATION_ROOM));
    }

    // ==================== saveRoom ====================

    @Test
    @DisplayName("Save room should call repository save")
    void saveRoom_success() {
        roomServices.saveRoom(room);

        verify(roomRepository).save(room);
    }

    // ==================== resetLaboratoryRoom ====================

    @Test
    @DisplayName("Reset laboratory room should reset queue numbers")
    void resetLaboratoryRoom_success() {
        Room labRoom1 = new Room();
        labRoom1.setRoomId(201);
        labRoom1.setRoomType(RoomType.LABORATORY_ROOM_NORMAL);
        labRoom1.setMedicalTestQueueNumber(5);
        labRoom1.setMedicalTestQueueNumberMax(10);

        Room labRoom2 = new Room();
        labRoom2.setRoomId(202);
        labRoom2.setRoomType(RoomType.LABORATORY_ROOM_ADMISSION);
        labRoom2.setMedicalTestQueueNumber(3);
        labRoom2.setMedicalTestQueueNumberMax(8);

        when(roomRepository.findByRoomTypeInAndDeletedIsFalse(
                List.of(RoomType.LABORATORY_ROOM_ADMISSION, RoomType.LABORATORY_ROOM_NORMAL)))
                .thenReturn(List.of(labRoom1, labRoom2));

        roomServices.resetLaboratoryRoom();

        assertThat(labRoom1.getMedicalTestQueueNumber()).isZero();
        assertThat(labRoom1.getMedicalTestQueueNumberMax()).isZero();
        assertThat(labRoom2.getMedicalTestQueueNumber()).isZero();
        assertThat(labRoom2.getMedicalTestQueueNumberMax()).isZero();
        verify(roomRepository).saveAll(List.of(labRoom1, labRoom2));
    }

    @Test
    @DisplayName("Reset laboratory room with no rooms should still call saveAll")
    void resetLaboratoryRoom_noRooms() {
        when(roomRepository.findByRoomTypeInAndDeletedIsFalse(
                List.of(RoomType.LABORATORY_ROOM_ADMISSION, RoomType.LABORATORY_ROOM_NORMAL)))
                .thenReturn(List.of());

        roomServices.resetLaboratoryRoom();

        verify(roomRepository).saveAll(List.of());
    }

    // ==================== getRoomStatistic ====================

    @Test
    @DisplayName("Get room statistic should return mapped statistics")
    void getRoomStatistic_success() {
        Nurse nurse = new Nurse();
        nurse.setDepartment(department);

        when(nurseServices.getNurseByToken("Bearer token123")).thenReturn(nurse);

        Object[] stat1 = new Object[]{RoomType.TREATMENT_ROOM_STANDARD, 5L, 20L, 12L};
        Object[] stat2 = new Object[]{RoomType.TREATMENT_ROOM_VIP, 3L, 9L, 6L};

        when(roomRepository.getRoomStatistic(department,
                List.of(RoomType.TREATMENT_ROOM_STANDARD, RoomType.TREATMENT_ROOM_VIP)))
                .thenReturn(List.of(stat1, stat2));

        var response = roomServices.getRoomStatistic("Bearer token123");

        assertThat(response).hasSize(2);
        assertThat(response).containsKey("treatment_room_standard");
        assertThat(response).containsKey("treatment_room_vip");
        assertThat(response.get("treatment_room_standard").totalRooms()).isEqualTo(5L);
        assertThat(response.get("treatment_room_standard").totalBed()).isEqualTo(20L);
        assertThat(response.get("treatment_room_standard").totalBedUsed()).isEqualTo(12L);
    }

    @Test
    @DisplayName("Get room statistic when nurse has no department should throw NotFoundException")
    void getRoomStatistic_noDepartment_throwsNotFound() {
        Nurse nurse = new Nurse();
        nurse.setDepartment(null);

        when(nurseServices.getNurseByToken("Bearer token123")).thenReturn(nurse);

        assertThatThrownBy(() -> roomServices.getRoomStatistic("Bearer token123"))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("Nurse does not belong to any department");
    }

    // ==================== getTreatmentRoomDetails ====================

    @Test
    @DisplayName("Get treatment room details for valid treatment room type should succeed")
    void getTreatmentRoomDetails_success() {
        Nurse nurse = new Nurse();
        nurse.setDepartment(department);

        when(nurseServices.getNurseByToken("Bearer token123")).thenReturn(nurse);

        Room treatmentRoom = new Room();
        treatmentRoom.setRoomId(301);
        treatmentRoom.setRoomName("Treatment Room 1");
        treatmentRoom.setRoomType(RoomType.TREATMENT_ROOM_STANDARD);
        treatmentRoom.setDepartment(department);
        treatmentRoom.setDeleted(false);

        when(roomRepository.findByDepartmentAndRoomTypeAndDeletedIsFalse(
                department, RoomType.TREATMENT_ROOM_STANDARD))
                .thenReturn(List.of(treatmentRoom));

        var response = roomServices.getTreatmentRoomDetails(
                "Bearer token123", RoomType.TREATMENT_ROOM_STANDARD);

        assertThat(response).hasSize(1);
    }

    @Test
    @DisplayName("Get treatment room details for non-treatment type should throw BadRequestException")
    void getTreatmentRoomDetails_invalidType_throwsBadRequest() {
        assertThatThrownBy(() -> roomServices.getTreatmentRoomDetails(
                "Bearer token123", RoomType.EXAMINATION_ROOM))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Room type is not treatment room");
    }

    @Test
    @DisplayName("Get treatment room details when nurse has no department should throw")
    void getTreatmentRoomDetails_noDepartment_throwsNotFound() {
        Nurse nurse = new Nurse();
        nurse.setDepartment(null);

        when(nurseServices.getNurseByToken("Bearer token123")).thenReturn(nurse);

        assertThatThrownBy(() -> roomServices.getTreatmentRoomDetails(
                "Bearer token123", RoomType.TREATMENT_ROOM_VIP))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("Nurse does not belong to any department");
    }
}
