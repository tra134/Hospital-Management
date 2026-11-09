package com.Hospital.api.modules.staff.service;

import com.Hospital.api.modules.staff.constant.NurseType;
import com.Hospital.api.modules.organization.constant.RoomType;
import com.Hospital.api.modules.schedule.constant.ScheduleSession;
import com.Hospital.api.modules.schedule.constant.ScheduleType;
import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.organization.entity.Department;
import com.Hospital.api.modules.staff.entity.Doctor;
import com.Hospital.api.modules.schedule.entity.DoctorSchedule;
import com.Hospital.api.modules.staff.entity.Nurse;
import com.Hospital.api.modules.schedule.entity.NurseSchedule;
import com.Hospital.api.modules.organization.entity.Room;
import com.Hospital.api.modules.account.repository.AccountRepository;
import com.Hospital.api.modules.staff.repository.NurseRepository;
import com.Hospital.api.modules.schedule.repository.NurseScheduleRepository;
import com.Hospital.api.modules.organization.repository.RoomRepository;
import com.Hospital.api.modules.organization.dto.response.RoomResponse;
import com.Hospital.api.modules.staff.dto.response.ActiveNurseResponse;
import com.Hospital.api.modules.schedule.dto.response.NurseScheduleItemResponse;
import com.Hospital.api.common.exception.BadRequestException;
import com.Hospital.api.common.exception.NotFoundException;
import com.Hospital.api.security.JwtTokenProvider;
import com.Hospital.api.modules.staff.service.impl.NurseServicesImpl;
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

import java.time.LocalDate;
import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NurseServiceTest {

    @Mock
    private NurseRepository nurseRepository;

    @Mock
    private NurseScheduleRepository nurseScheduleRepository;

    @Mock
    private JwtTokenProvider jwtTokenProvider;

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private RoomRepository roomRepository;

    @InjectMocks
    private NurseServicesImpl nurseServices;

    private Nurse nurse;
    private UUID staffId;
    private Department department;

    @BeforeEach
    void setUp() {
        staffId = UUID.randomUUID();

        department = new Department();
        department.setDepartmentId(1);
        department.setDepartmentName("Cardiology");

        nurse = new Nurse();
        nurse.setStaffId(staffId);
        nurse.setFullName("Nurse Jane");
        nurse.setNurseType(NurseType.CLINICAL_NURSE);
        nurse.setHeadOfDepartment(false);
        nurse.setDepartment(department);
        nurse.setDeleted(false);
        nurse.setNurseSchedules(new ArrayList<>());
    }

    // ==================== getNurseById ====================

    @Test
    @DisplayName("Get nurse by existing ID should return nurse")
    void getNurseById_success() {
        when(nurseRepository.findById(staffId)).thenReturn(Optional.of(nurse));

        Nurse result = nurseServices.getNurseById(staffId);

        assertThat(result).isNotNull();
        assertThat(result.getStaffId()).isEqualTo(staffId);
        assertThat(result.getFullName()).isEqualTo("Nurse Jane");
        verify(nurseRepository).findById(staffId);
    }

    @Test
    @DisplayName("Get nurse by non-existing ID should throw NotFoundException")
    void getNurseById_notFound_throwsException() {
        UUID unknownId = UUID.randomUUID();
        when(nurseRepository.findById(unknownId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> nurseServices.getNurseById(unknownId))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("Nurse not found");
    }

    // ==================== deleteHeadNurse ====================

    @Test
    @DisplayName("Delete head nurse should remove head status")
    void deleteHeadNurse_success() {
        nurse.setHeadOfDepartment(true);
        when(nurseRepository.findById(staffId)).thenReturn(Optional.of(nurse));
        when(nurseRepository.save(any(Nurse.class))).thenAnswer(inv -> inv.getArgument(0));

        boolean result = nurseServices.deleteHeadNurse(staffId);

        assertThat(result).isTrue();
        assertThat(nurse.isHeadOfDepartment()).isFalse();
        verify(nurseRepository).save(nurse);
    }

    @Test
    @DisplayName("Delete head nurse with non-existing ID should throw")
    void deleteHeadNurse_notFound_throwsException() {
        UUID unknownId = UUID.randomUUID();
        when(nurseRepository.findById(unknownId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> nurseServices.deleteHeadNurse(unknownId))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("Nurse not found");
    }

    // ==================== getNurseByToken ====================

    @Test
    @DisplayName("Get nurse by valid token should succeed")
    void getNurseByToken_success() {
        UUID userId = UUID.randomUUID();
        Account account = new Account();
        account.setUserId(userId);
        account.setStaff(nurse);
        account.setDeleted(false);

        when(jwtTokenProvider.getUserIdFromJwt("validtoken")).thenReturn(userId.toString());
        when(accountRepository.findById(userId)).thenReturn(Optional.of(account));
        when(nurseRepository.findById(staffId)).thenReturn(Optional.of(nurse));

        Nurse result = nurseServices.getNurseByToken("Bearer validtoken");

        assertThat(result).isNotNull();
        assertThat(result.getFullName()).isEqualTo("Nurse Jane");
        verify(jwtTokenProvider).getUserIdFromJwt("validtoken");
    }

    @Test
    @DisplayName("Get nurse by token with non-existing account should throw")
    void getNurseByToken_accountNotFound_throwsException() {
        UUID userId = UUID.randomUUID();

        when(jwtTokenProvider.getUserIdFromJwt("validtoken")).thenReturn(userId.toString());
        when(accountRepository.findById(userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> nurseServices.getNurseByToken("Bearer validtoken"))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("Account not found");
    }

    @Test
    @DisplayName("Get nurse by token with deleted account should throw")
    void getNurseByToken_deletedAccount_throwsException() {
        UUID userId = UUID.randomUUID();
        Account account = new Account();
        account.setUserId(userId);
        account.setDeleted(true);

        when(jwtTokenProvider.getUserIdFromJwt("validtoken")).thenReturn(userId.toString());
        when(accountRepository.findById(userId)).thenReturn(Optional.of(account));

        assertThatThrownBy(() -> nurseServices.getNurseByToken("Bearer validtoken"))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("Account not found");
    }

    @Test
    @DisplayName("Get nurse by token with no staff should throw")
    void getNurseByToken_noStaff_throwsException() {
        UUID userId = UUID.randomUUID();
        Account account = new Account();
        account.setUserId(userId);
        account.setStaff(null);
        account.setDeleted(false);

        when(jwtTokenProvider.getUserIdFromJwt("validtoken")).thenReturn(userId.toString());
        when(accountRepository.findById(userId)).thenReturn(Optional.of(account));

        assertThatThrownBy(() -> nurseServices.getNurseByToken("Bearer validtoken"))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("Nurse not found");
    }

    @Test
    @DisplayName("Get nurse by token with deleted nurse should throw")
    void getNurseByToken_deletedNurse_throwsException() {
        UUID userId = UUID.randomUUID();
        nurse.setDeleted(true);
        Account account = new Account();
        account.setUserId(userId);
        account.setStaff(nurse);
        account.setDeleted(false);

        when(jwtTokenProvider.getUserIdFromJwt("validtoken")).thenReturn(userId.toString());
        when(accountRepository.findById(userId)).thenReturn(Optional.of(account));
        when(nurseRepository.findById(staffId)).thenReturn(Optional.of(nurse));

        assertThatThrownBy(() -> nurseServices.getNurseByToken("Bearer validtoken"))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("Nurse not found");
    }

    // ==================== getNursesNotInDepartment ====================

    @Test
    @DisplayName("Get nurses not in department should return list")
    void getNursesNotInDepartment_success() {
        Nurse unassignedNurse = new Nurse();
        unassignedNurse.setStaffId(UUID.randomUUID());
        unassignedNurse.setDepartment(null);
        unassignedNurse.setNurseType(NurseType.CLINICAL_NURSE);

        when(nurseRepository.findByDepartmentIsNullAndNurseTypeIsNotNullAndDeletedIsFalse())
                .thenReturn(List.of(unassignedNurse));

        List<ActiveNurseResponse> result = nurseServices.getNursesNotInDepartment();

        assertThat(result).hasSize(1);
        verify(nurseRepository).findByDepartmentIsNullAndNurseTypeIsNotNullAndDeletedIsFalse();
    }

    @Test
    @DisplayName("Get nurses not in department when none exist should return empty list")
    void getNursesNotInDepartment_empty() {
        when(nurseRepository.findByDepartmentIsNullAndNurseTypeIsNotNullAndDeletedIsFalse())
                .thenReturn(List.of());

        List<ActiveNurseResponse> result = nurseServices.getNursesNotInDepartment();

        assertThat(result).isEmpty();
    }

    // ==================== getRoomsDepartment ====================

    @Test
    @DisplayName("Get rooms by department should return list of RoomResponse")
    void getRoomsDepartment_success() {
        Room room = new Room();
        room.setRoomId(101);
        room.setRoomName("Room A");
        room.setRoomType(RoomType.EXAMINATION_ROOM);
        room.setDepartment(department);
        room.setDeleted(false);

        UUID userId = UUID.randomUUID();
        Account account = new Account();
        account.setUserId(userId);
        account.setStaff(nurse);
        account.setDeleted(false);

        when(jwtTokenProvider.getUserIdFromJwt("validtoken")).thenReturn(userId.toString());
        when(accountRepository.findById(userId)).thenReturn(Optional.of(account));
        when(nurseRepository.findById(staffId)).thenReturn(Optional.of(nurse));
        when(roomRepository.findByDepartmentAndRoomTypeAndDeletedIsFalse(
                department, RoomType.EXAMINATION_ROOM))
                .thenReturn(List.of(room));

        List<RoomResponse> result = nurseServices.getRoomsDepartment(
                "Bearer validtoken", RoomType.EXAMINATION_ROOM);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).roomName()).isEqualTo("Room A");
    }

    // ==================== getNurseSchedules ====================

    @Test
    @DisplayName("Get clinical nurse schedules should return examination schedules")
    void getNurseSchedules_clinicalNurse_success() {
        NurseSchedule schedule = new NurseSchedule();
        schedule.setNurseScheduleId(UUID.randomUUID());
        schedule.setNurse(nurse);
        schedule.setNurseName("Nurse Jane");
        schedule.setScheduleType(ScheduleType.EXAMINATION);
        schedule.setDeleted(false);

        nurse.getNurseSchedules().add(schedule);

        when(nurseRepository.findById(staffId)).thenReturn(Optional.of(nurse));
        when(jwtTokenProvider.getUserIdFromJwt("validtoken")).thenReturn(staffId.toString());

        Account account = new Account();
        account.setUserId(UUID.randomUUID());
        account.setStaff(nurse);
        account.setDeleted(false);
        when(accountRepository.findById(any(UUID.class))).thenReturn(Optional.of(account));

        List<NurseScheduleItemResponse> result = nurseServices.getNurseSchedules(
                "Bearer validtoken", null, null);

        assertThat(result).hasSize(1);
    }

    @Test
    @DisplayName("Get inpatient nurse schedules without month/year should throw BadRequestException")
    void getNurseSchedules_inpatientNurse_noMonthYear_throwsBadRequest() {
        nurse.setNurseType(NurseType.INPATIENT_NURSE);

        when(nurseRepository.findById(staffId)).thenReturn(Optional.of(nurse));
        when(jwtTokenProvider.getUserIdFromJwt("validtoken")).thenReturn(staffId.toString());

        Account account = new Account();
        account.setUserId(UUID.randomUUID());
        account.setStaff(nurse);
        account.setDeleted(false);
        when(accountRepository.findById(any(UUID.class))).thenReturn(Optional.of(account));

        assertThatThrownBy(() -> nurseServices.getNurseSchedules(
                "Bearer validtoken", null, null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Month and year are required");
    }

    // ==================== getTodayExaminationSchedules ====================

    @Test
    @DisplayName("Get today examination schedules should return list")
    void getTodayExaminationSchedules_success() {
        DoctorSchedule doctorSchedule = new DoctorSchedule();
        doctorSchedule.setDoctorScheduleId(UUID.randomUUID());
        doctorSchedule.setDate(LocalDate.now());
        doctorSchedule.setScheduleSession(ScheduleSession.MORNING);

        Doctor doctor = new Doctor();
        doctor.setStaffId(UUID.randomUUID());
        doctor.setFullName("Dr. Smith");
        doctorSchedule.setDoctor(doctor);

        Room room = new Room();
        room.setRoomName("Room A");
        room.setDepartment(department);
        doctorSchedule.setRoom(room);

        when(nurseRepository.findById(staffId)).thenReturn(Optional.of(nurse));
        when(jwtTokenProvider.getUserIdFromJwt("validtoken")).thenReturn(staffId.toString());

        Account account = new Account();
        account.setUserId(UUID.randomUUID());
        account.setStaff(nurse);
        account.setDeleted(false);
        when(accountRepository.findById(any(UUID.class))).thenReturn(Optional.of(account));

        when(nurseScheduleRepository.findTodayExaminationSchedules(
                eq(nurse), any(LocalDate.class), eq(ScheduleType.EXAMINATION)))
                .thenReturn(List.of(doctorSchedule));

        var result = nurseServices.getTodayExaminationSchedules("Bearer validtoken");

        assertThat(result).hasSize(1);
        verify(nurseScheduleRepository).findTodayExaminationSchedules(
                eq(nurse), any(LocalDate.class), eq(ScheduleType.EXAMINATION));
    }

    // ==================== deleteExaminationRoomSchedule ====================

    @Test
    @DisplayName("Delete examination room schedule should succeed")
    void deleteExaminationRoomSchedule_success() {
        UUID scheduleId = UUID.randomUUID();
        NurseSchedule schedule = new NurseSchedule();
        schedule.setNurseScheduleId(scheduleId);
        schedule.setNurse(nurse);

        when(nurseRepository.findById(staffId)).thenReturn(Optional.of(nurse));
        when(jwtTokenProvider.getUserIdFromJwt("validtoken")).thenReturn(staffId.toString());

        Account account = new Account();
        account.setUserId(UUID.randomUUID());
        account.setStaff(nurse);
        account.setDeleted(false);
        when(accountRepository.findById(any(UUID.class))).thenReturn(Optional.of(account));

        when(nurseScheduleRepository.findByNurseScheduleId(scheduleId))
                .thenReturn(Optional.of(schedule));

        boolean result = nurseServices.deleteExaminationRoomSchedule(
                "Bearer validtoken", scheduleId);

        assertThat(result).isTrue();
        verify(nurseScheduleRepository).delete(schedule);
    }

    @Test
    @DisplayName("Delete non-existing examination room schedule should throw")
    void deleteExaminationRoomSchedule_notFound_throwsException() {
        UUID scheduleId = UUID.randomUUID();

        when(nurseRepository.findById(staffId)).thenReturn(Optional.of(nurse));
        when(jwtTokenProvider.getUserIdFromJwt("validtoken")).thenReturn(staffId.toString());

        Account account = new Account();
        account.setUserId(UUID.randomUUID());
        account.setStaff(nurse);
        account.setDeleted(false);
        when(accountRepository.findById(any(UUID.class))).thenReturn(Optional.of(account));

        when(nurseScheduleRepository.findByNurseScheduleId(scheduleId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> nurseServices.deleteExaminationRoomSchedule(
                "Bearer validtoken", scheduleId))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("Schedule not found");
    }

    @Test
    @DisplayName("Delete schedule belonging to different department should throw")
    void deleteExaminationRoomSchedule_differentDepartment_throwsException() {
        UUID scheduleId = UUID.randomUUID();

        Department otherDepartment = new Department();
        otherDepartment.setDepartmentId(99);

        Nurse otherNurse = new Nurse();
        otherNurse.setStaffId(UUID.randomUUID());
        otherNurse.setDepartment(otherDepartment);

        NurseSchedule schedule = new NurseSchedule();
        schedule.setNurseScheduleId(scheduleId);
        schedule.setNurse(otherNurse);

        when(nurseRepository.findById(staffId)).thenReturn(Optional.of(nurse));
        when(jwtTokenProvider.getUserIdFromJwt("validtoken")).thenReturn(staffId.toString());

        Account account = new Account();
        account.setUserId(UUID.randomUUID());
        account.setStaff(nurse);
        account.setDeleted(false);
        when(accountRepository.findById(any(UUID.class))).thenReturn(Optional.of(account));

        when(nurseScheduleRepository.findByNurseScheduleId(scheduleId))
                .thenReturn(Optional.of(schedule));

        assertThatThrownBy(() -> nurseServices.deleteExaminationRoomSchedule(
                "Bearer validtoken", scheduleId))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("Schedule not found");
    }

    // ==================== getExaminationRoomSchedules ====================

    @Test
    @DisplayName("Get examination room schedules for valid room should succeed")
    void getExaminationRoomSchedules_success() {
        int roomId = 101;
        Room room = new Room();
        room.setRoomId(roomId);
        room.setRoomType(RoomType.EXAMINATION_ROOM);
        room.setDepartment(department);
        room.setDeleted(false);

        when(nurseRepository.findById(staffId)).thenReturn(Optional.of(nurse));
        when(jwtTokenProvider.getUserIdFromJwt("validtoken")).thenReturn(staffId.toString());

        Account account = new Account();
        account.setUserId(UUID.randomUUID());
        account.setStaff(nurse);
        account.setDeleted(false);
        when(accountRepository.findById(any(UUID.class))).thenReturn(Optional.of(account));

        when(roomRepository.findRoomByRoomIdAndDepartmentAndDeletedIsFalse(roomId, department))
                .thenReturn(Optional.of(room));

        NurseSchedule schedule = new NurseSchedule();
        schedule.setNurseScheduleId(UUID.randomUUID());
        schedule.setRoom(room);
        schedule.setScheduleType(ScheduleType.EXAMINATION);
        schedule.setDeleted(false);

        when(nurseScheduleRepository.findByRoomAndScheduleTypeAndDeletedIsFalse(
                room, ScheduleType.EXAMINATION))
                .thenReturn(List.of(schedule));

        var result = nurseServices.getExaminationRoomSchedules(
                "Bearer validtoken", roomId);

        assertThat(result).hasSize(1);
    }

    @Test
    @DisplayName("Get examination room schedules for non-examination room should throw")
    void getExaminationRoomSchedules_notExaminationRoom_throwsBadRequest() {
        int roomId = 101;
        Room room = new Room();
        room.setRoomId(roomId);
        room.setRoomType(RoomType.TREATMENT_ROOM_STANDARD);
        room.setDepartment(department);
        room.setDeleted(false);

        when(nurseRepository.findById(staffId)).thenReturn(Optional.of(nurse));
        when(jwtTokenProvider.getUserIdFromJwt("validtoken")).thenReturn(staffId.toString());

        Account account = new Account();
        account.setUserId(UUID.randomUUID());
        account.setStaff(nurse);
        account.setDeleted(false);
        when(accountRepository.findById(any(UUID.class))).thenReturn(Optional.of(account));

        when(roomRepository.findRoomByRoomIdAndDepartmentAndDeletedIsFalse(roomId, department))
                .thenReturn(Optional.of(room));

        assertThatThrownBy(() -> nurseServices.getExaminationRoomSchedules(
                "Bearer validtoken", roomId))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Room is not examination room");
    }

    @Test
    @DisplayName("Get examination room schedules for non-existing room should throw")
    void getExaminationRoomSchedules_roomNotFound_throwsException() {
        int roomId = 999;

        when(nurseRepository.findById(staffId)).thenReturn(Optional.of(nurse));
        when(jwtTokenProvider.getUserIdFromJwt("validtoken")).thenReturn(staffId.toString());

        Account account = new Account();
        account.setUserId(UUID.randomUUID());
        account.setStaff(nurse);
        account.setDeleted(false);
        when(accountRepository.findById(any(UUID.class))).thenReturn(Optional.of(account));

        when(roomRepository.findRoomByRoomIdAndDepartmentAndDeletedIsFalse(roomId, department))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> nurseServices.getExaminationRoomSchedules(
                "Bearer validtoken", roomId))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("Room not found");
    }

    // ==================== createInpatientRoomSchedules ====================

    @Test
    @DisplayName("Create inpatient room schedules with non-treatment room should throw")
    void createInpatientRoomSchedules_notTreatmentRoom_throwsBadRequest() {
        int roomId = 101;
        Room room = new Room();
        room.setRoomId(roomId);
        room.setRoomType(RoomType.EXAMINATION_ROOM);
        room.setDepartment(department);
        room.setDeleted(false);

        when(nurseRepository.findById(staffId)).thenReturn(Optional.of(nurse));
        when(jwtTokenProvider.getUserIdFromJwt("validtoken")).thenReturn(staffId.toString());

        Account account = new Account();
        account.setUserId(UUID.randomUUID());
        account.setStaff(nurse);
        account.setDeleted(false);
        when(accountRepository.findById(any(UUID.class))).thenReturn(Optional.of(account));

        when(roomRepository.findRoomByRoomIdAndDepartmentAndDeletedIsFalse(roomId, department))
                .thenReturn(Optional.of(room));

        var request = new com.Hospital.api.modules.schedule.dto.request.CreateInpatientNurseScheduleRequest(
                UUID.randomUUID(), 101, null, null, null, null);

        assertThatThrownBy(() -> nurseServices.createInpatientRoomSchedules(
                "Bearer validtoken", roomId, request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Room is not treatment room");
    }

    // ==================== getPaginationActiveNursesDepartment ====================

    @Test
    @DisplayName("Get paginated active nurses should return result")
    void getPaginationActiveNursesDepartment_success() {
        when(nurseRepository.findById(staffId)).thenReturn(Optional.of(nurse));
        when(jwtTokenProvider.getUserIdFromJwt("validtoken")).thenReturn(staffId.toString());

        Account account = new Account();
        account.setUserId(UUID.randomUUID());
        account.setStaff(nurse);
        account.setDeleted(false);
        when(accountRepository.findById(any(UUID.class))).thenReturn(Optional.of(account));

        Nurse activeNurse = new Nurse();
        activeNurse.setStaffId(UUID.randomUUID());
        activeNurse.setFullName("Active Nurse");
        activeNurse.setDepartment(department);
        activeNurse.setNurseType(NurseType.CLINICAL_NURSE);

        Page<Nurse> nursePage = new PageImpl<>(
                List.of(activeNurse),
                PageRequest.of(0, 5),
                1);

        when(nurseRepository.findByFullNameContainingAndDepartmentAndNurseTypeAndDeletedIsFalse(
                anyString(), eq(department), eq(NurseType.CLINICAL_NURSE), any()))
                .thenReturn(nursePage);

        var result = nurseServices.getPaginationActiveNursesDepartment(
                "Bearer validtoken", "", NurseType.CLINICAL_NURSE, 0, 5);

        assertThat(result).isNotNull();
        assertThat(result.items()).hasSize(1);
        assertThat(result.totalItems()).isEqualTo(1);
    }

    @Test
    @DisplayName("Negative page and zero limit are clamped to page 0, limit 1 for nurses")
    void activeNurses_clampsPaging() {
        nurse.setHeadOfDepartment(true);
        when(jwtTokenProvider.getUserIdFromJwt("validtoken")).thenReturn(UUID.randomUUID().toString());
        Account account = new Account();
        account.setUserId(UUID.randomUUID());
        account.setStaff(nurse);
        when(accountRepository.findById(any(UUID.class))).thenReturn(Optional.of(account));
        when(nurseRepository.findById(nurse.getStaffId())).thenReturn(Optional.of(nurse));
        when(nurseRepository.findByFullNameContainingAndDepartmentAndNurseTypeAndDeletedIsFalse(
                anyString(), eq(department), eq(NurseType.CLINICAL_NURSE), any()))
                .thenReturn(new PageImpl<>(List.of()));

        var result = nurseServices.getPaginationActiveNursesDepartment(
                "Bearer validtoken", "", NurseType.CLINICAL_NURSE, -1, 0);

        org.mockito.ArgumentCaptor<org.springframework.data.domain.Pageable> captor =
                org.mockito.ArgumentCaptor.forClass(org.springframework.data.domain.Pageable.class);
        verify(nurseRepository).findByFullNameContainingAndDepartmentAndNurseTypeAndDeletedIsFalse(
                anyString(), eq(department), eq(NurseType.CLINICAL_NURSE), captor.capture());
        assertThat(captor.getValue()).isEqualTo(PageRequest.of(0, 1));
        assertThat(result.page()).isZero();
        assertThat(result.limit()).isEqualTo(1);
    }
}
