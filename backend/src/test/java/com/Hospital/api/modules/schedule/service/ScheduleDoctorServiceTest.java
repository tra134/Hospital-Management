package com.Hospital.api.modules.schedule.service;

import com.Hospital.api.common.exception.BadRequestException;
import com.Hospital.api.common.util.DateCommon;
import com.Hospital.api.integration.firebase.IFirebaseServices;
import com.Hospital.api.modules.account.repository.AccountRepository;
import com.Hospital.api.modules.booking.entity.Booking;
import com.Hospital.api.modules.booking.repository.BookingRepository;
import com.Hospital.api.modules.examination.constant.MedicalExamState;
import com.Hospital.api.modules.examination.repository.MedicalExaminationRepository;
import com.Hospital.api.modules.notification.repository.NotificationRepository;
import com.Hospital.api.modules.booking.dto.response.QueueBookingResponse;
import com.Hospital.api.modules.organization.entity.Department;
import com.Hospital.api.modules.organization.entity.MedicalService;
import com.Hospital.api.modules.organization.entity.Room;
import com.Hospital.api.modules.organization.service.IMedicalServiceServices;
import com.Hospital.api.modules.organization.service.IRoomServices;
import com.Hospital.api.modules.schedule.constant.ScheduleSession;
import com.Hospital.api.modules.schedule.dto.response.DoctorScheduleItemResponse;
import com.Hospital.api.modules.schedule.dto.request.UpdateDoctorScheduleRequest;
import com.Hospital.api.modules.schedule.dto.response.DoctorScheduleRoomResponse;
import com.Hospital.api.modules.schedule.dto.response.ScheduleRoomHeadDoctorResponse;
import com.Hospital.api.modules.schedule.entity.DoctorSchedule;
import com.Hospital.api.modules.schedule.repository.DoctorScheduleRepository;
import com.Hospital.api.modules.schedule.service.impl.ScheduleDoctorServicesImpl;
import com.Hospital.api.modules.staff.entity.Doctor;
import com.Hospital.api.modules.staff.repository.DoctorRepository;
import com.Hospital.api.modules.staff.service.IDoctorServices;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ScheduleDoctorServiceTest {

    @Mock
    private IDoctorServices doctorServices;
    @Mock
    private IMedicalServiceServices medicalServiceServices;
    @Mock
    private IRoomServices roomServices;
    @Mock
    private DoctorScheduleRepository doctorScheduleRepository;
    @Mock
    private DoctorRepository doctorRepository;
    @Mock
    private MedicalExaminationRepository examinationRepository;
    @Mock
    private BookingRepository bookingRepository;
    @Mock
    private ITimeSlotServices timeSlotServices;
    @Mock
    private NotificationRepository notificationRepository;
    @Mock
    private AccountRepository accountRepository;
    @Mock
    private IFirebaseServices firebaseServices;

    @InjectMocks
    private ScheduleDoctorServicesImpl service;

    private DoctorSchedule schedule(ScheduleSession session, boolean deleted) {
        DoctorSchedule schedule = new DoctorSchedule();
        schedule.setDoctorScheduleId(UUID.randomUUID());
        schedule.setScheduleSession(session);
        schedule.setDate(LocalDate.of(2026, 1, 10));
        schedule.setDeleted(deleted);
        return schedule;
    }

    @Test
    @DisplayName("Waiting search passes yesterday and today as dates")
    void waitingSearch_usesLocalDates() {
        Doctor doctor = new Doctor();
        doctor.setStaffId(UUID.randomUUID());
        DoctorSchedule schedule = schedule(ScheduleSession.MORNING, false);
        schedule.setDoctor(doctor);
        schedule.setMedicalService(new MedicalService());
        when(doctorServices.getDoctorByToken("t")).thenReturn(doctor);
        when(doctorScheduleRepository.findById(schedule.getDoctorScheduleId())).thenReturn(java.util.Optional.of(schedule));
        when(examinationRepository.findWaitingAndAnotherScheduleExamRecord(
                any(), any(), any(), any(), any(), any(LocalDate.class), any(LocalDate.class), any(Pageable.class)))
                .thenReturn(Page.empty());

        service.searchMedicalExaminationRecord("t", schedule.getDoctorScheduleId(), "", MedicalExamState.WAITING, 0, 10);

        ArgumentCaptor<LocalDate> start = ArgumentCaptor.forClass(LocalDate.class);
        ArgumentCaptor<LocalDate> end = ArgumentCaptor.forClass(LocalDate.class);
        verify(examinationRepository).findWaitingAndAnotherScheduleExamRecord(
                any(), any(), any(), eq(MedicalExamState.WAITING), eq(MedicalExamState.PROCESSING),
                start.capture(), end.capture(), any(Pageable.class));
        LocalDate today = LocalDate.now(DateCommon.ZONE);
        assertThat(end.getValue()).isEqualTo(today);
        assertThat(start.getValue()).isEqualTo(today.minusDays(1));
    }

    @Test
    @DisplayName("A doctor cannot take a record into another doctor's schedule")
    void scheduleById_otherDoctor() {
        Doctor me = new Doctor();
        me.setStaffId(UUID.randomUUID());
        Doctor other = new Doctor();
        other.setStaffId(UUID.randomUUID());
        DoctorSchedule schedule = schedule(ScheduleSession.MORNING, false);
        schedule.setDoctor(other);
        when(doctorServices.getDoctorByToken("t")).thenReturn(me);
        when(doctorScheduleRepository.findById(schedule.getDoctorScheduleId())).thenReturn(java.util.Optional.of(schedule));

        assertThatThrownBy(() -> service.doctorGetScheduleById("t", schedule.getDoctorScheduleId()))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    @DisplayName("A doctor gets their own schedule by id")
    void scheduleById_own() {
        Doctor me = new Doctor();
        me.setStaffId(UUID.randomUUID());
        DoctorSchedule schedule = schedule(ScheduleSession.MORNING, false);
        schedule.setDoctor(me);
        when(doctorServices.getDoctorByToken("t")).thenReturn(me);
        when(doctorScheduleRepository.findById(schedule.getDoctorScheduleId())).thenReturn(java.util.Optional.of(schedule));

        assertThat(service.doctorGetScheduleById("t", schedule.getDoctorScheduleId())).isSameAs(schedule);
    }

    @Test
    @DisplayName("Today's schedules come out in session order")
    void todaySchedules_sortedBySession() {
        Doctor doctor = new Doctor();
        when(doctorServices.getDoctorByToken("t")).thenReturn(doctor);
        when(doctorScheduleRepository.findByDoctorAndDateAndDeletedIsFalseOrderByScheduleSessionAsc(any(), any()))
                .thenReturn(List.of(schedule(ScheduleSession.AFTERNOON, false), schedule(ScheduleSession.MORNING, false)));

        List<DoctorScheduleItemResponse> result = service.getTodayDoctorSchedules("t");

        assertThat(result).extracting(DoctorScheduleItemResponse::scheduleSession)
                .containsExactly(ScheduleSession.MORNING, ScheduleSession.AFTERNOON);
    }

    @Test
    @DisplayName("Admin room list skips deleted schedules")
    void adminRoomList_filtersDeleted() {
        Room room = new Room();
        when(roomServices.findRoomById(1)).thenReturn(room);
        when(doctorScheduleRepository.findByRoomAndDateOrderByScheduleSession(any(), any()))
                .thenReturn(List.of(schedule(ScheduleSession.AFTERNOON, true), schedule(ScheduleSession.AFTERNOON, false),
                        schedule(ScheduleSession.MORNING, false)));

        List<DoctorScheduleRoomResponse> result = service.getDoctorSchedulesByRoomAndDateAdmin(1, LocalDate.of(2026, 1, 10));

        assertThat(result).hasSize(2);
        assertThat(result).extracting(DoctorScheduleRoomResponse::scheduleSession)
                .containsExactly(ScheduleSession.MORNING, ScheduleSession.AFTERNOON);
    }

    @Test
    @DisplayName("A missing departmentId is rejected")
    void departmentSchedules_nullDepartment() {
        assertThatThrownBy(() -> service.getDoctorSchedulesByDepartmentId(null))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    @DisplayName("Queue bookings come out in ascending queue order")
    void queueNumber_bookingsAscending() {
        DoctorSchedule schedule = schedule(ScheduleSession.MORNING, false);
        schedule.setDate(LocalDate.now(DateCommon.ZONE));
        Booking b7 = new Booking();
        b7.setQueueNumber(7);
        Booking b6 = new Booking();
        b6.setQueueNumber(6);
        when(doctorScheduleRepository.findById(schedule.getDoctorScheduleId())).thenReturn(java.util.Optional.of(schedule));
        when(bookingRepository.findBookingsByTimeSlot_DoctorScheduleAndQueueNumberLessThanEqualAndDeletedIsFalseOrderByQueueNumberDesc(
                any(), anyInt(), any(Pageable.class))).thenReturn(new PageImpl<>(List.of(b7, b6)));

        QueueBookingResponse result = service.getQueueNumber(schedule.getDoctorScheduleId());

        assertThat(result.queueBookingItems()).extracting(item -> item.queueNumber())
                .containsExactly(6, 7);
    }

    @Test
    @DisplayName("A session with no schedule gives an item with zero bookings")
    void headDoctorSchedule_missingSessionGivesEmptyItem() {
        Doctor doctor = new Doctor();
        doctor.setStaffId(UUID.randomUUID());
        Department department = new Department();
        department.setDepartmentId(1);
        department.setHeadDoctor(doctor);
        doctor.setDepartment(department);
        Room room = new Room();
        room.setDepartment(department);
        when(doctorServices.getDoctorByToken("t")).thenReturn(doctor);
        when(roomServices.findRoomById(1)).thenReturn(room);
        when(doctorScheduleRepository.findByRoomAndScheduleSessionAndDateAndDeletedIsFalse(any(), any(), any()))
                .thenReturn(null);

        ScheduleRoomHeadDoctorResponse result = service.getScheduleHeadDoctor("t", 1, LocalDate.of(2026, 1, 10));

        assertThat(result.morning()).isNotNull();
        assertThat(result.morning().numberOfBookings()).isZero();
        assertThat(result.night()).isNotNull();
    }

    private Doctor headOf(Department department) {
        Doctor head = new Doctor();
        head.setStaffId(UUID.randomUUID());
        head.setDepartment(department);
        department.setHeadDoctor(head);
        return head;
    }

    private Department department(int id) {
        Department department = new Department();
        department.setDepartmentId(id);
        return department;
    }

    @Test
    @DisplayName("A head doctor cannot delete another department's schedule")
    void delete_otherDepartment_rejected() {
        when(doctorServices.getDoctorByToken("t")).thenReturn(headOf(department(1)));
        Room room = new Room();
        room.setDepartment(department(2));
        DoctorSchedule schedule = schedule(ScheduleSession.MORNING, false);
        schedule.setRoom(room);
        when(doctorScheduleRepository.findById(schedule.getDoctorScheduleId())).thenReturn(java.util.Optional.of(schedule));

        assertThatThrownBy(() -> service.deleteDoctorSchedule("t", schedule.getDoctorScheduleId()))
                .isInstanceOf(BadRequestException.class);
        assertThat(schedule.isDeleted()).isFalse();
    }

    @Test
    @DisplayName("A past schedule cannot be edited, whatever date the request sends")
    void update_pastSchedule_rejected() {
        Department department = department(1);
        Doctor head = headOf(department);
        when(doctorServices.getDoctorByToken("t")).thenReturn(head);
        when(doctorServices.getDoctorById(head.getStaffId())).thenReturn(head);
        Room room = new Room();
        room.setDepartment(department);
        DoctorSchedule schedule = schedule(ScheduleSession.MORNING, false);
        schedule.setDate(LocalDate.now(DateCommon.ZONE).minusDays(1));
        schedule.setRoom(room);
        when(doctorScheduleRepository.findById(schedule.getDoctorScheduleId())).thenReturn(java.util.Optional.of(schedule));
        UpdateDoctorScheduleRequest request = new UpdateDoctorScheduleRequest(
                head.getStaffId(), 5, LocalDate.now(DateCommon.ZONE).plusDays(7));

        assertThatThrownBy(() -> service.updateDoctorSchedule("t", schedule.getDoctorScheduleId(), request))
                .isInstanceOf(BadRequestException.class);
    }
}
