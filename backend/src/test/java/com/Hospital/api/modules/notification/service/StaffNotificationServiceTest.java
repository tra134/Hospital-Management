package com.Hospital.api.modules.notification.service;

import com.Hospital.api.common.dto.PaginationResponse;
import com.Hospital.api.common.exception.BadRequestException;
import com.Hospital.api.integration.firebase.AccountPushSender;
import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.account.service.IAccountServices;
import com.Hospital.api.modules.notification.constant.StaffNotificationRole;
import com.Hospital.api.modules.notification.constant.StaffNotificationType;
import com.Hospital.api.modules.notification.dto.response.StaffNotificationResponse;
import com.Hospital.api.modules.notification.entity.StaffNotification;
import com.Hospital.api.modules.notification.event.StaffNotificationEvent;
import com.Hospital.api.modules.notification.repository.StaffNotificationRepository;
import com.Hospital.api.modules.notification.service.impl.StaffNotificationListener;
import com.Hospital.api.modules.notification.service.impl.StaffNotificationServicesImpl;
import com.Hospital.api.modules.staff.entity.Cashier;
import com.Hospital.api.modules.staff.entity.Doctor;
import com.Hospital.api.modules.staff.entity.LaboratoryTechnician;
import com.Hospital.api.modules.staff.entity.Nurse;
import com.Hospital.api.modules.staff.entity.Pharmacist;
import com.Hospital.api.modules.staff.entity.Staff;
import com.Hospital.api.modules.staff.repository.CashierRepository;
import com.Hospital.api.modules.staff.repository.DoctorRepository;
import com.Hospital.api.modules.staff.repository.LaboratoryTechnicianRepository;
import com.Hospital.api.modules.staff.repository.NurseRepository;
import com.Hospital.api.modules.staff.repository.PharmacistRepository;
import com.Hospital.api.modules.staff.repository.StaffRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StaffNotificationServiceTest {

    @Mock
    private IAccountServices accountServices;
    @Mock
    private StaffNotificationRepository notificationRepository;
    @Mock
    private StaffRepository staffRepository;
    @Mock
    private DoctorRepository doctorRepository;
    @Mock
    private NurseRepository nurseRepository;
    @Mock
    private PharmacistRepository pharmacistRepository;
    @Mock
    private CashierRepository cashierRepository;
    @Mock
    private LaboratoryTechnicianRepository laboratoryTechnicianRepository;
    @Mock
    private AccountPushSender pushSender;

    @InjectMocks
    private StaffNotificationServicesImpl service;

    private Doctor doctor;

    @BeforeEach
    void setUp() {
        doctor = new Doctor();
        doctor.setStaffId(UUID.randomUUID());
    }

    private void signedInAs(Staff staff) {
        Account account = new Account();
        account.setStaff(staff);
        when(accountServices.findAccountByToken("t")).thenReturn(account);
    }

    private static <T extends Staff> T staff(T staff) {
        staff.setStaffId(UUID.randomUUID());
        return staff;
    }

    private StaffNotificationEvent event(StaffNotificationRole role, Integer departmentId) {
        return StaffNotificationEvent.toRole(role, departmentId, StaffNotificationType.PRESCRIPTION_READY,
                "Đơn thuốc chờ cấp", "RX1", "PRESCRIPTION", UUID.randomUUID());
    }

    @SuppressWarnings("unchecked")
    private List<StaffNotification> saved() {
        ArgumentCaptor<List<StaffNotification>> captor = ArgumentCaptor.forClass(List.class);
        verify(notificationRepository).saveAll(captor.capture());
        return captor.getValue();
    }

    // ---- delivery ----

    @Test
    @DisplayName("A pharmacy notification is stored once for every pharmacist, each with their own read flag")
    void deliver_toAllPharmacists() {
        Pharmacist first = staff(new Pharmacist());
        Pharmacist second = staff(new Pharmacist());
        when(pharmacistRepository.findByDeletedIsFalse()).thenReturn(List.of(first, second));

        int stored = service.deliver(event(StaffNotificationRole.PHARMACIST, null));

        assertThat(stored).isEqualTo(2);
        List<StaffNotification> rows = saved();
        assertThat(rows).extracting(StaffNotification::getRecipientStaffId)
                .containsExactly(first.getStaffId(), second.getStaffId());
        assertThat(rows).allSatisfy(row -> {
            assertThat(row.isRead()).isFalse();
            assertThat(row.getRecipientRole()).isEqualTo(StaffNotificationRole.PHARMACIST);
            assertThat(row.getType()).isEqualTo(StaffNotificationType.PRESCRIPTION_READY);
            assertThat(row.getReferenceType()).isEqualTo("PRESCRIPTION");
        });
    }

    @Test
    @DisplayName("Lab and cashier notifications go to the lab technicians and the cashiers")
    void deliver_labAndCashier() {
        LaboratoryTechnician tech = staff(new LaboratoryTechnician());
        Cashier cashier = staff(new Cashier());
        when(laboratoryTechnicianRepository.findByDeletedIsFalse()).thenReturn(List.of(tech));
        when(cashierRepository.findByDeletedIsFalse()).thenReturn(List.of(cashier));

        service.deliver(event(StaffNotificationRole.LABORATORY_TECHNICIAN, null));
        service.deliver(event(StaffNotificationRole.CASHIER, null));

        verify(laboratoryTechnicianRepository).findByDeletedIsFalse();
        verify(cashierRepository).findByDeletedIsFalse();
    }

    @Test
    @DisplayName("A head role is narrowed to the department in the event")
    void deliver_headRolesByDepartment() {
        Nurse headNurse = staff(new Nurse());
        Doctor headDoctor = staff(new Doctor());
        when(nurseRepository.findByDepartment_DepartmentIdAndHeadOfDepartmentIsTrueAndDeletedIsFalse(4))
                .thenReturn(List.of(headNurse));
        when(doctorRepository.findByDepartment_DepartmentIdAndHeadOfDepartmentIsTrueAndDeletedIsFalse(4))
                .thenReturn(List.of(headDoctor));

        assertThat(service.deliver(event(StaffNotificationRole.HEAD_NURSE, 4))).isEqualTo(1);
        assertThat(service.deliver(event(StaffNotificationRole.HEAD_DOCTOR, 4))).isEqualTo(1);
        verify(notificationRepository, org.mockito.Mockito.times(2)).saveAll(any());
    }

    @Test
    @DisplayName("A head role without a department reaches nobody")
    void deliver_headRoleWithoutDepartment() {
        assertThat(service.deliver(event(StaffNotificationRole.HEAD_NURSE, null))).isZero();
        verify(notificationRepository, never()).saveAll(any());
    }

    @Test
    @DisplayName("A notification for one staff member is stored only if they still exist")
    void deliver_toOneStaff() {
        when(staffRepository.findById(doctor.getStaffId())).thenReturn(Optional.of(doctor));

        int stored = service.deliver(StaffNotificationEvent.toStaff(doctor.getStaffId(),
                StaffNotificationType.MEDICAL_TEST_RESULT_READY, "Có kết quả", "X-quang", "MEDICAL_TEST", "id"));

        assertThat(stored).isEqualTo(1);
        assertThat(saved().get(0).getRecipientStaffId()).isEqualTo(doctor.getStaffId());

        UUID gone = UUID.randomUUID();
        when(staffRepository.findById(gone)).thenReturn(Optional.empty());
        assertThat(service.deliver(StaffNotificationEvent.toStaff(gone,
                StaffNotificationType.MEDICAL_TEST_RESULT_READY, "x", "y", "MEDICAL_TEST", "id"))).isZero();
    }

    @Test
    @DisplayName("A deleted staff member gets no notification")
    void deliver_skipsDeletedStaff() {
        doctor.setDeleted(true);
        when(staffRepository.findById(doctor.getStaffId())).thenReturn(Optional.of(doctor));

        assertThat(service.deliver(StaffNotificationEvent.toStaff(doctor.getStaffId(),
                StaffNotificationType.MEDICAL_TEST_RESULT_READY, "x", "y", "MEDICAL_TEST", "id"))).isZero();
        verify(notificationRepository, never()).saveAll(any());
    }

    @Test
    @DisplayName("Text longer than the column is cut instead of failing the insert")
    void deliver_cutsLongText() {
        Cashier cashier = staff(new Cashier());
        when(cashierRepository.findByDeletedIsFalse()).thenReturn(List.of(cashier));

        service.deliver(StaffNotificationEvent.toRole(StaffNotificationRole.CASHIER, null,
                StaffNotificationType.PAYMENT_REQUIRED, "t".repeat(400), "c".repeat(2000), "X", "1"));

        StaffNotification row = saved().get(0);
        assertThat(row.getTitle()).hasSize(255);
        assertThat(row.getContent()).hasSize(1000).endsWith("…");
    }

    @Test
    @DisplayName("Each recipient's account gets a push with the title, the text and what it is about")
    void deliver_pushes() {
        Account account = new Account();
        Pharmacist pharmacist = staff(new Pharmacist());
        pharmacist.setAccount(account);
        when(pharmacistRepository.findByDeletedIsFalse()).thenReturn(List.of(pharmacist));

        service.deliver(event(StaffNotificationRole.PHARMACIST, null));

        verify(pushSender).push(eq(account), eq("Đơn thuốc chờ cấp"), eq("RX1"), anyMap());
    }

    @Test
    @DisplayName("A failing push does not undo the stored notification")
    void deliver_pushFailureIgnored() {
        Pharmacist pharmacist = staff(new Pharmacist());
        when(pharmacistRepository.findByDeletedIsFalse()).thenReturn(List.of(pharmacist));
        when(pushSender.push(any(), anyString(), anyString(), anyMap())).thenThrow(new RuntimeException("fcm down"));

        assertThat(service.deliver(event(StaffNotificationRole.PHARMACIST, null))).isEqualTo(1);
        verify(notificationRepository).saveAll(any());
    }

    // ---- listener ----

    @Test
    @DisplayName("The listener hands the event to the service and swallows a failure")
    void listener_swallowsFailure() {
        IStaffNotificationServices services = org.mockito.Mockito.mock(IStaffNotificationServices.class);
        StaffNotificationListener listener = new StaffNotificationListener(services);
        StaffNotificationEvent event = event(StaffNotificationRole.CASHIER, null);
        doThrow(new RuntimeException("db down")).when(services).deliver(event);

        assertThatCode(() -> listener.onStaffNotification(event)).doesNotThrowAnyException();
        verify(services).deliver(event);
    }

    // ---- list, count, read ----

    @Test
    @DisplayName("The list is paged from 1, newest first, for the signed-in staff member only")
    void list_all() {
        signedInAs(doctor);
        StaffNotification row = row(false);
        when(notificationRepository.findByRecipientStaffIdOrderByCreatedAtDesc(eq(doctor.getStaffId()), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(row)));

        PaginationResponse<StaffNotificationResponse> page = service.getNotifications("t", false, 1, 10);

        assertThat(page.items()).hasSize(1);
        assertThat(page.items().get(0).read()).isFalse();
        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(notificationRepository).findByRecipientStaffIdOrderByCreatedAtDesc(any(), pageable.capture());
        assertThat(pageable.getValue().getPageNumber()).isZero();
    }

    @Test
    @DisplayName("unreadOnly lists only unread notifications")
    void list_unreadOnly() {
        signedInAs(doctor);
        when(notificationRepository.findByRecipientStaffIdAndReadFalseOrderByCreatedAtDesc(
                eq(doctor.getStaffId()), any(Pageable.class))).thenReturn(new PageImpl<>(List.of(row(false))));

        service.getNotifications("t", true, 2, 5);

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(notificationRepository).findByRecipientStaffIdAndReadFalseOrderByCreatedAtDesc(any(), pageable.capture());
        assertThat(pageable.getValue().getPageNumber()).isEqualTo(1);
        assertThat(pageable.getValue().getPageSize()).isEqualTo(5);
        verify(notificationRepository, never()).findByRecipientStaffIdOrderByCreatedAtDesc(any(), any());
    }

    @Test
    @DisplayName("The unread count is the caller's own")
    void countUnread() {
        signedInAs(doctor);
        when(notificationRepository.countByRecipientStaffIdAndReadFalse(doctor.getStaffId())).thenReturn(3L);

        assertThat(service.countUnread("t")).isEqualTo(3);
    }

    @Test
    @DisplayName("Marking a notification as read stamps the time")
    void markAsRead() {
        signedInAs(doctor);
        StaffNotification row = row(false);
        when(notificationRepository.findByStaffNotificationIdAndRecipientStaffId(row.getStaffNotificationId(),
                doctor.getStaffId())).thenReturn(Optional.of(row));

        service.markAsRead("t", row.getStaffNotificationId());

        assertThat(row.isRead()).isTrue();
        assertThat(row.getReadAt()).isNotNull();
        verify(notificationRepository).save(row);
    }

    @Test
    @DisplayName("An already read notification is left alone")
    void markAsRead_twice() {
        signedInAs(doctor);
        StaffNotification row = row(true);
        Instant firstRead = row.getReadAt();
        when(notificationRepository.findByStaffNotificationIdAndRecipientStaffId(row.getStaffNotificationId(),
                doctor.getStaffId())).thenReturn(Optional.of(row));

        service.markAsRead("t", row.getStaffNotificationId());

        assertThat(row.getReadAt()).isEqualTo(firstRead);
        verify(notificationRepository, never()).save(any());
    }

    @Test
    @DisplayName("Another staff member's notification is not found")
    void markAsRead_notYours() {
        signedInAs(doctor);
        UUID other = UUID.randomUUID();
        when(notificationRepository.findByStaffNotificationIdAndRecipientStaffId(other, doctor.getStaffId()))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.markAsRead("t", other)).isInstanceOf(BadRequestException.class);
    }

    @Test
    @DisplayName("Mark all as read returns how many changed")
    void markAllAsRead() {
        signedInAs(doctor);
        when(notificationRepository.markAllRead(eq(doctor.getStaffId()), any(Instant.class))).thenReturn(4);

        assertThat(service.markAllAsRead("t")).isEqualTo(4);
    }

    @Test
    @DisplayName("A patient account has no staff notifications; a bad token is rejected")
    void rejectsNonStaffAndBadToken() {
        Account patient = new Account();
        when(accountServices.findAccountByToken("t")).thenReturn(patient);
        assertThatThrownBy(() -> service.countUnread("t")).isInstanceOf(BadRequestException.class);

        when(accountServices.findAccountByToken("bad")).thenReturn(null);
        assertThatThrownBy(() -> service.countUnread("bad")).isInstanceOf(BadRequestException.class);
    }

    private StaffNotification row(boolean read) {
        StaffNotification row = new StaffNotification();
        row.setStaffNotificationId(UUID.randomUUID());
        row.setRecipientStaffId(doctor.getStaffId());
        row.setType(StaffNotificationType.PAYMENT_REQUIRED);
        row.setTitle("t");
        row.setRead(read);
        row.setReadAt(read ? Instant.parse("2026-12-01T00:00:00Z") : null);
        return row;
    }
}
