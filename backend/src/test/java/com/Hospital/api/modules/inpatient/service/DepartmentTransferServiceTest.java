package com.Hospital.api.modules.inpatient.service;

import com.Hospital.api.common.dto.PaginationResponse;
import com.Hospital.api.common.exception.BadRequestException;
import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.account.service.IAccountServices;
import com.Hospital.api.modules.inpatient.constant.DepartmentTransferState;
import com.Hospital.api.modules.inpatient.constant.HospitalAdmissionState;
import com.Hospital.api.modules.inpatient.dto.request.AcceptDepartmentTransferRequest;
import com.Hospital.api.modules.inpatient.dto.request.CreateDepartmentTransferRequest;
import com.Hospital.api.modules.inpatient.dto.request.RejectDepartmentTransferRequest;
import com.Hospital.api.modules.inpatient.dto.response.DepartmentTransferResponse;
import com.Hospital.api.modules.inpatient.entity.DepartmentTransfer;
import com.Hospital.api.modules.inpatient.entity.HospitalAdmission;
import com.Hospital.api.modules.inpatient.repository.DepartmentTransferRepository;
import com.Hospital.api.modules.inpatient.repository.HospitalAdmissionRepository;
import com.Hospital.api.modules.inpatient.service.impl.DepartmentTransferServicesImpl;
import com.Hospital.api.modules.notification.constant.StaffNotificationRole;
import com.Hospital.api.modules.notification.constant.StaffNotificationType;
import com.Hospital.api.modules.notification.event.StaffNotificationEvent;
import com.Hospital.api.modules.organization.constant.RoomType;
import com.Hospital.api.modules.organization.entity.Department;
import com.Hospital.api.modules.organization.entity.Room;
import com.Hospital.api.modules.organization.repository.DepartmentRepository;
import com.Hospital.api.modules.organization.service.IRoomServices;
import com.Hospital.api.modules.patient.entity.PatientProfile;
import com.Hospital.api.modules.payment.constant.Fee;
import com.Hospital.api.modules.staff.entity.Cashier;
import com.Hospital.api.modules.staff.entity.Doctor;
import com.Hospital.api.modules.staff.entity.Nurse;
import com.Hospital.api.modules.staff.service.IDoctorServices;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static com.Hospital.api.common.util.DateCommon.ZONE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DepartmentTransferServiceTest {

    @Mock
    private DepartmentTransferRepository transferRepository;
    @Mock
    private HospitalAdmissionRepository hospitalAdmissionRepository;
    @Mock
    private DepartmentRepository departmentRepository;
    @Mock
    private IRoomServices roomServices;
    @Mock
    private IDoctorServices doctorServices;
    @Mock
    private IAccountServices accountServices;
    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private DepartmentTransferServicesImpl service;

    private Department surgery;
    private Department cardiology;
    private Doctor treatingDoctor;
    private Doctor headSurgeon;
    private Doctor headCardiologist;
    private Nurse headNurseCardiology;
    private Room oldRoom;
    private Room newRoom;
    private HospitalAdmission admission;

    @BeforeEach
    void setUp() {
        surgery = department(1, "Ngoại");
        cardiology = department(2, "Tim mạch");

        treatingDoctor = doctor(surgery, false, "BS Điều trị");
        headSurgeon = doctor(surgery, true, "Trưởng khoa Ngoại");
        headCardiologist = doctor(cardiology, true, "Trưởng khoa Tim");
        headNurseCardiology = new Nurse();
        headNurseCardiology.setStaffId(UUID.randomUUID());
        headNurseCardiology.setFullName("ĐD trưởng Tim");
        headNurseCardiology.setDepartment(cardiology);
        headNurseCardiology.setHeadOfDepartment(true);

        oldRoom = room(10, surgery, RoomType.TREATMENT_ROOM_STANDARD, 3, 4);
        newRoom = room(20, cardiology, RoomType.TREATMENT_ROOM_VIP, 1, 2);

        PatientProfile profile = new PatientProfile();
        profile.setFullName("Nguyễn Văn A");
        admission = new HospitalAdmission();
        admission.setHospitalAdmissionId(UUID.randomUUID());
        admission.setHospitalAdmissionCode("HA1");
        admission.setPatientProfile(profile);
        admission.setDepartment(surgery);
        admission.setDoctor(treatingDoctor);
        admission.setRoom(oldRoom);
        admission.setRoomFee(Fee.STANDARD_ROOM_FEE);
        admission.setAdmissionDate(LocalDate.now(ZONE).minusDays(3));
        admission.setState(HospitalAdmissionState.BEING_TREATED);
    }

    private static Department department(int id, String name) {
        Department department = new Department();
        department.setDepartmentId(id);
        department.setDepartmentName(name);
        return department;
    }

    private static Doctor doctor(Department department, boolean head, String name) {
        Doctor doctor = new Doctor();
        doctor.setStaffId(UUID.randomUUID());
        doctor.setFullName(name);
        doctor.setDepartment(department);
        doctor.setHeadOfDepartment(head);
        return doctor;
    }

    private static Room room(int id, Department department, RoomType type, int used, int capacity) {
        Room room = new Room();
        room.setRoomId(id);
        room.setRoomName("P" + id);
        room.setDepartment(department);
        room.setRoomType(type);
        room.setBeingUsed(used);
        room.setCapacity(capacity);
        return room;
    }

    private void signedInAs(com.Hospital.api.modules.staff.entity.Staff staff) {
        Account account = new Account();
        account.setStaff(staff);
        when(accountServices.findAccountByToken("t")).thenReturn(account);
    }

    private void givenAdmission() {
        when(hospitalAdmissionRepository.findByHospitalAdmissionIdAndDeletedIsFalse(admission.getHospitalAdmissionId()))
                .thenReturn(Optional.of(admission));
    }

    private CreateDepartmentTransferRequest createRequest() {
        return new CreateDepartmentTransferRequest(admission.getHospitalAdmissionId(), 2, "Cần theo dõi tim");
    }

    private DepartmentTransfer requested() {
        DepartmentTransfer transfer = newTransfer();
        when(transferRepository.findById(transfer.getDepartmentTransferId())).thenReturn(Optional.of(transfer));
        return transfer;
    }

    private DepartmentTransfer newTransfer() {
        DepartmentTransfer transfer = new DepartmentTransfer();
        transfer.setDepartmentTransferId(UUID.randomUUID());
        transfer.setHospitalAdmission(admission);
        transfer.setFromDepartment(surgery);
        transfer.setToDepartment(cardiology);
        transfer.setRequestedBy(treatingDoctor);
        transfer.setState(DepartmentTransferState.REQUESTED);
        return transfer;
    }

    // ---- request ----

    @Test
    @DisplayName("The treating doctor requests a transfer and the receiving department's heads are told")
    void request_byTreatingDoctor() {
        signedInAs(treatingDoctor);
        givenAdmission();
        when(departmentRepository.findById(2)).thenReturn(Optional.of(cardiology));

        DepartmentTransferResponse response = service.requestTransfer("t", createRequest());

        ArgumentCaptor<DepartmentTransfer> saved = ArgumentCaptor.forClass(DepartmentTransfer.class);
        verify(transferRepository).save(saved.capture());
        assertThat(saved.getValue().getState()).isEqualTo(DepartmentTransferState.REQUESTED);
        assertThat(saved.getValue().getFromDepartment()).isSameAs(surgery);
        assertThat(saved.getValue().getToDepartment()).isSameAs(cardiology);
        assertThat(saved.getValue().getFromDoctor()).isSameAs(treatingDoctor);
        assertThat(response.toDepartmentName()).isEqualTo("Tim mạch");

        ArgumentCaptor<Object> events = ArgumentCaptor.forClass(Object.class);
        verify(eventPublisher, Mockito.times(2)).publishEvent(events.capture());
        assertThat(events.getAllValues()).allSatisfy(e -> {
            StaffNotificationEvent event = (StaffNotificationEvent) e;
            assertThat(event.recipientDepartmentId()).isEqualTo(2);
            assertThat(event.type()).isEqualTo(StaffNotificationType.DEPARTMENT_TRANSFER_REQUESTED);
        });
        assertThat(events.getAllValues()).extracting(e -> ((StaffNotificationEvent) e).recipientRole())
                .containsExactly(StaffNotificationRole.HEAD_NURSE, StaffNotificationRole.HEAD_DOCTOR);
    }

    @Test
    @DisplayName("The head doctor of the patient's department may request a transfer for a colleague's patient")
    void request_byHeadDoctor() {
        signedInAs(headSurgeon);
        givenAdmission();
        when(departmentRepository.findById(2)).thenReturn(Optional.of(cardiology));

        service.requestTransfer("t", createRequest());

        verify(transferRepository).save(any(DepartmentTransfer.class));
    }

    @Test
    @DisplayName("A doctor of another department cannot request a transfer")
    void request_otherDepartment() {
        signedInAs(headCardiologist);
        givenAdmission();

        assertThatThrownBy(() -> service.requestTransfer("t", createRequest()))
                .isInstanceOf(BadRequestException.class).hasMessage("Permission denied");
        verify(transferRepository, never()).save(any());
    }

    @Test
    @DisplayName("A colleague who is neither the treating doctor nor the head cannot request a transfer")
    void request_colleagueNotTreating() {
        signedInAs(doctor(surgery, false, "Đồng nghiệp"));
        givenAdmission();

        assertThatThrownBy(() -> service.requestTransfer("t", createRequest()))
                .isInstanceOf(BadRequestException.class);
        verify(transferRepository, never()).save(any());
    }

    @Test
    @DisplayName("A nurse cannot request a transfer")
    void request_nurse() {
        signedInAs(headNurseCardiology);

        assertThatThrownBy(() -> service.requestTransfer("t", createRequest()))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    @DisplayName("Only a patient being treated can be transferred")
    void request_notBeingTreated() {
        signedInAs(treatingDoctor);
        givenAdmission();
        admission.setState(HospitalAdmissionState.WAITING_FOR_TREATMENT);

        assertThatThrownBy(() -> service.requestTransfer("t", createRequest()))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Only a patient being treated can be transferred");
    }

    @Test
    @DisplayName("A transfer to the department the patient is already in is rejected")
    void request_sameDepartment() {
        signedInAs(treatingDoctor);
        givenAdmission();
        when(departmentRepository.findById(2)).thenReturn(Optional.of(surgery));

        assertThatThrownBy(() -> service.requestTransfer("t", createRequest()))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    @DisplayName("A deleted target department is not found")
    void request_deletedDepartment() {
        signedInAs(treatingDoctor);
        givenAdmission();
        cardiology.setDeleted(true);
        when(departmentRepository.findById(2)).thenReturn(Optional.of(cardiology));

        assertThatThrownBy(() -> service.requestTransfer("t", createRequest()))
                .isInstanceOf(com.Hospital.api.common.exception.NotFoundException.class);
    }

    @Test
    @DisplayName("Only one transfer can wait for an answer at a time")
    void request_alreadyRequested() {
        signedInAs(treatingDoctor);
        givenAdmission();
        when(departmentRepository.findById(2)).thenReturn(Optional.of(cardiology));
        when(transferRepository.existsByHospitalAdmissionAndState(admission, DepartmentTransferState.REQUESTED))
                .thenReturn(true);

        assertThatThrownBy(() -> service.requestTransfer("t", createRequest()))
                .isInstanceOf(BadRequestException.class);
        verify(transferRepository, never()).save(any());
    }

    @Test
    @DisplayName("A transfer cannot be requested after the discharge fee is paid")
    void request_afterDischargePaid() {
        signedInAs(treatingDoctor);
        givenAdmission();
        admission.setPaidDischargeFee(true);

        assertThatThrownBy(() -> service.requestTransfer("t", createRequest()))
                .isInstanceOf(BadRequestException.class);
    }

    // ---- accept ----

    @Test
    @DisplayName("Accepting frees the old bed, takes the new one and re-assigns the admission")
    void accept_movesPatient() {
        DepartmentTransfer transfer = requested();
        signedInAs(headCardiologist);
        when(roomServices.findRoomByIdForUpdate(10)).thenReturn(oldRoom);
        when(roomServices.findRoomByIdForUpdate(20)).thenReturn(newRoom);
        Doctor newDoctor = doctor(cardiology, false, "BS Tim");
        when(doctorServices.getDoctorById(newDoctor.getStaffId())).thenReturn(newDoctor);

        DepartmentTransferResponse response = service.acceptTransfer("t", transfer.getDepartmentTransferId(),
                new AcceptDepartmentTransferRequest(20, newDoctor.getStaffId()));

        assertThat(oldRoom.getBeingUsed()).isEqualTo(2);
        assertThat(newRoom.getBeingUsed()).isEqualTo(2);
        verify(roomServices).saveRoom(oldRoom);
        verify(roomServices).saveRoom(newRoom);

        assertThat(admission.getDepartment()).isSameAs(cardiology);
        assertThat(admission.getDoctor()).isSameAs(newDoctor);
        assertThat(admission.getDoctorName()).isEqualTo("BS Tim");
        assertThat(admission.getRoom()).isSameAs(newRoom);
        assertThat(admission.getRoomFee()).isEqualByComparingTo(Fee.VIP_ROOM_FEE);
        assertThat(admission.getNurse()).isNull();
        verify(hospitalAdmissionRepository).save(admission);

        // The old stay is kept on the transfer, so the bill can charge each room at its own rate.
        assertThat(transfer.getState()).isEqualTo(DepartmentTransferState.ACCEPTED);
        assertThat(transfer.getPreviousRoomFee()).isEqualByComparingTo(Fee.STANDARD_ROOM_FEE);
        assertThat(transfer.getPreviousRoomType()).isEqualTo(RoomType.TREATMENT_ROOM_STANDARD);
        assertThat(transfer.getPreviousRoomStartDate()).isEqualTo(LocalDate.now(ZONE).minusDays(3));
        assertThat(transfer.getTransferDate()).isEqualTo(LocalDate.now(ZONE));
        assertThat(transfer.getFromRoom()).isSameAs(oldRoom);
        assertThat(transfer.getToRoom()).isSameAs(newRoom);
        assertThat(transfer.getFromDoctor()).isSameAs(treatingDoctor);
        assertThat(transfer.getRespondedBy()).isSameAs(headCardiologist);
        assertThat(response.state()).isEqualTo(DepartmentTransferState.ACCEPTED);

        ArgumentCaptor<Object> event = ArgumentCaptor.forClass(Object.class);
        verify(eventPublisher).publishEvent(event.capture());
        StaffNotificationEvent sent = (StaffNotificationEvent) event.getValue();
        assertThat(sent.recipientStaffId()).isEqualTo(treatingDoctor.getStaffId());
        assertThat(sent.type()).isEqualTo(StaffNotificationType.DEPARTMENT_TRANSFER_ACCEPTED);
    }

    @Test
    @DisplayName("Both rooms are locked in id order, whichever way the patient moves")
    void accept_locksRoomsInIdOrder() {
        DepartmentTransfer transfer = requested();
        signedInAs(headCardiologist);
        // The new room has the lower id this time.
        newRoom.setRoomId(5);
        when(roomServices.findRoomByIdForUpdate(10)).thenReturn(oldRoom);
        when(roomServices.findRoomByIdForUpdate(5)).thenReturn(newRoom);

        service.acceptTransfer("t", transfer.getDepartmentTransferId(),
                new AcceptDepartmentTransferRequest(5, null));

        InOrder order = Mockito.inOrder(roomServices);
        order.verify(roomServices).findRoomByIdForUpdate(5);
        order.verify(roomServices).findRoomByIdForUpdate(10);
    }

    @Test
    @DisplayName("The head nurse of the receiving department accepts; the head doctor must then be named")
    void accept_headNurseNeedsDoctor() {
        DepartmentTransfer transfer = requested();
        signedInAs(headNurseCardiology);

        assertThatThrownBy(() -> service.acceptTransfer("t", transfer.getDepartmentTransferId(),
                new AcceptDepartmentTransferRequest(20, null)))
                .isInstanceOf(BadRequestException.class).hasMessage("Doctor id is required");
    }

    @Test
    @DisplayName("A head nurse's acceptance records the nurse on the admission")
    void accept_byHeadNurse() {
        DepartmentTransfer transfer = requested();
        signedInAs(headNurseCardiology);
        when(roomServices.findRoomByIdForUpdate(10)).thenReturn(oldRoom);
        when(roomServices.findRoomByIdForUpdate(20)).thenReturn(newRoom);
        when(doctorServices.getDoctorById(headCardiologist.getStaffId())).thenReturn(headCardiologist);

        service.acceptTransfer("t", transfer.getDepartmentTransferId(),
                new AcceptDepartmentTransferRequest(20, headCardiologist.getStaffId()));

        assertThat(admission.getNurse()).isSameAs(headNurseCardiology);
        assertThat(admission.getDoctor()).isSameAs(headCardiologist);
    }

    @Test
    @DisplayName("When the head doctor accepts without naming a doctor, they take the patient")
    void accept_headDoctorTakesPatient() {
        DepartmentTransfer transfer = requested();
        signedInAs(headCardiologist);
        when(roomServices.findRoomByIdForUpdate(10)).thenReturn(oldRoom);
        when(roomServices.findRoomByIdForUpdate(20)).thenReturn(newRoom);

        service.acceptTransfer("t", transfer.getDepartmentTransferId(), new AcceptDepartmentTransferRequest(20, null));

        assertThat(admission.getDoctor()).isSameAs(headCardiologist);
    }

    @Test
    @DisplayName("A doctor from another department cannot take over the patient")
    void accept_doctorFromWrongDepartment() {
        DepartmentTransfer transfer = requested();
        signedInAs(headCardiologist);
        when(doctorServices.getDoctorById(treatingDoctor.getStaffId())).thenReturn(treatingDoctor);

        assertThatThrownBy(() -> service.acceptTransfer("t", transfer.getDepartmentTransferId(),
                new AcceptDepartmentTransferRequest(20, treatingDoctor.getStaffId())))
                .isInstanceOf(BadRequestException.class);
        verify(hospitalAdmissionRepository, never()).save(any());
    }

    @Test
    @DisplayName("A full room is refused and nothing changes")
    void accept_roomFull() {
        DepartmentTransfer transfer = requested();
        signedInAs(headCardiologist);
        newRoom.setBeingUsed(2);
        when(roomServices.findRoomByIdForUpdate(10)).thenReturn(oldRoom);
        when(roomServices.findRoomByIdForUpdate(20)).thenReturn(newRoom);

        assertThatThrownBy(() -> service.acceptTransfer("t", transfer.getDepartmentTransferId(),
                new AcceptDepartmentTransferRequest(20, null)))
                .isInstanceOf(BadRequestException.class).hasMessage("Room is full");
        assertThat(oldRoom.getBeingUsed()).isEqualTo(3);
        assertThat(admission.getDepartment()).isSameAs(surgery);
        assertThat(transfer.getState()).isEqualTo(DepartmentTransferState.REQUESTED);
    }

    @Test
    @DisplayName("A room of another department, or one that is not a treatment room, is refused")
    void accept_wrongRoom() {
        DepartmentTransfer transfer = requested();
        signedInAs(headCardiologist);
        when(roomServices.findRoomByIdForUpdate(10)).thenReturn(oldRoom);
        Room foreign = room(20, surgery, RoomType.TREATMENT_ROOM_STANDARD, 0, 4);
        when(roomServices.findRoomByIdForUpdate(20)).thenReturn(foreign);

        assertThatThrownBy(() -> service.acceptTransfer("t", transfer.getDepartmentTransferId(),
                new AcceptDepartmentTransferRequest(20, null)))
                .isInstanceOf(BadRequestException.class);

        Room lab = room(20, cardiology, RoomType.LABORATORY_ROOM_NORMAL, 0, 4);
        when(roomServices.findRoomByIdForUpdate(20)).thenReturn(lab);
        assertThatThrownBy(() -> service.acceptTransfer("t", transfer.getDepartmentTransferId(),
                new AcceptDepartmentTransferRequest(20, null)))
                .isInstanceOf(BadRequestException.class);
        verify(roomServices, never()).saveRoom(any());
    }

    @Test
    @DisplayName("Only the receiving department's head can accept")
    void accept_notReceivingDepartment() {
        DepartmentTransfer transfer = requested();
        signedInAs(headSurgeon);

        assertThatThrownBy(() -> service.acceptTransfer("t", transfer.getDepartmentTransferId(),
                new AcceptDepartmentTransferRequest(20, null)))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    @DisplayName("A doctor or nurse who is not a head cannot answer a transfer")
    void accept_notHead() {
        signedInAs(doctor(cardiology, false, "BS thường"));

        assertThatThrownBy(() -> service.acceptTransfer("t", UUID.randomUUID(),
                new AcceptDepartmentTransferRequest(20, null)))
                .isInstanceOf(BadRequestException.class);
        verify(transferRepository, never()).findById(any());
    }

    @Test
    @DisplayName("Other staff such as a cashier cannot answer a transfer")
    void accept_otherStaff() {
        signedInAs(new Cashier());

        assertThatThrownBy(() -> service.rejectTransfer("t", UUID.randomUUID(),
                new RejectDepartmentTransferRequest("x")))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    @DisplayName("A transfer that was already answered cannot be answered again")
    void accept_twice() {
        DepartmentTransfer transfer = requested();
        transfer.setState(DepartmentTransferState.ACCEPTED);
        signedInAs(headCardiologist);

        assertThatThrownBy(() -> service.acceptTransfer("t", transfer.getDepartmentTransferId(),
                new AcceptDepartmentTransferRequest(20, null)))
                .isInstanceOf(BadRequestException.class);
        verify(roomServices, never()).findRoomByIdForUpdate(anyInt());
    }

    @Test
    @DisplayName("A patient who was discharged in the meantime cannot be moved")
    void accept_admissionNoLongerBeingTreated() {
        DepartmentTransfer transfer = requested();
        admission.setState(HospitalAdmissionState.DISCHARGED);
        signedInAs(headCardiologist);

        assertThatThrownBy(() -> service.acceptTransfer("t", transfer.getDepartmentTransferId(),
                new AcceptDepartmentTransferRequest(20, null)))
                .isInstanceOf(BadRequestException.class);
    }

    // ---- reject ----

    @Test
    @DisplayName("Rejecting keeps the patient where they are and tells the requesting doctor why")
    void reject_keepsPatient() {
        DepartmentTransfer transfer = requested();
        signedInAs(headCardiologist);

        DepartmentTransferResponse response = service.rejectTransfer("t", transfer.getDepartmentTransferId(),
                new RejectDepartmentTransferRequest("Hết giường"));

        assertThat(response.state()).isEqualTo(DepartmentTransferState.REJECTED);
        assertThat(transfer.getRejectReason()).isEqualTo("Hết giường");
        assertThat(admission.getDepartment()).isSameAs(surgery);
        verify(roomServices, never()).saveRoom(any());
        ArgumentCaptor<Object> event = ArgumentCaptor.forClass(Object.class);
        verify(eventPublisher).publishEvent(event.capture());
        assertThat(((StaffNotificationEvent) event.getValue()).type())
                .isEqualTo(StaffNotificationType.DEPARTMENT_TRANSFER_REJECTED);
    }

    // ---- lists ----

    @Test
    @DisplayName("Incoming transfers are those asked of the caller's own department")
    void incoming_forOwnDepartment() {
        signedInAs(headCardiologist);
        DepartmentTransfer transfer = newTransfer();
        when(transferRepository.findByToDepartmentAndStateOrderByRequestedAtDesc(
                any(Department.class), any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(transfer)));

        PaginationResponse<DepartmentTransferResponse> page = service.getIncomingTransfers(
                "t", DepartmentTransferState.REQUESTED, 1, 10);

        assertThat(page.items()).hasSize(1);
        assertThat(page.page()).isEqualTo(1);
        ArgumentCaptor<Department> department = ArgumentCaptor.forClass(Department.class);
        verify(transferRepository).findByToDepartmentAndStateOrderByRequestedAtDesc(
                department.capture(), any(), any());
        assertThat(department.getValue()).isSameAs(cardiology);
    }

    @Test
    @DisplayName("Without a state filter all incoming transfers are listed")
    void incoming_allStates() {
        signedInAs(headNurseCardiology);
        when(transferRepository.findByToDepartmentOrderByRequestedAtDesc(any(Department.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));

        service.getIncomingTransfers("t", null, 0, 0);

        verify(transferRepository).findByToDepartmentOrderByRequestedAtDesc(any(Department.class), any(Pageable.class));
    }

    @Test
    @DisplayName("Outgoing transfers are those the caller's department asked for")
    void outgoing_forOwnDepartment() {
        signedInAs(treatingDoctor);
        when(transferRepository.findByFromDepartmentOrderByRequestedAtDesc(any(Department.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));

        service.getOutgoingTransfers("t", null, 1, 5);

        ArgumentCaptor<Department> department = ArgumentCaptor.forClass(Department.class);
        verify(transferRepository).findByFromDepartmentOrderByRequestedAtDesc(department.capture(), any());
        assertThat(department.getValue()).isSameAs(surgery);
    }

    @Test
    @DisplayName("The history of an admission shows every transfer to staff of any department involved")
    void history_involvedDepartment() {
        signedInAs(headCardiologist);
        givenAdmission();
        DepartmentTransfer transfer = newTransfer();
        when(transferRepository.findByHospitalAdmissionOrderByRequestedAtAsc(admission))
                .thenReturn(List.of(transfer));

        List<DepartmentTransferResponse> history = service.getTransferHistory("t", admission.getHospitalAdmissionId());

        assertThat(history).hasSize(1);
        assertThat(history.get(0).fromDepartmentName()).isEqualTo("Ngoại");
    }

    @Test
    @DisplayName("Staff of an unrelated department cannot read the history")
    void history_unrelatedDepartment() {
        signedInAs(doctor(department(3, "Nhi"), false, "BS Nhi"));
        givenAdmission();
        when(transferRepository.findByHospitalAdmissionOrderByRequestedAtAsc(admission)).thenReturn(List.of());

        assertThatThrownBy(() -> service.getTransferHistory("t", admission.getHospitalAdmissionId()))
                .isInstanceOf(BadRequestException.class);
    }

    private static int anyInt() {
        return org.mockito.ArgumentMatchers.anyInt();
    }
}
