package com.Hospital.api.modules.inpatient.service;

import com.Hospital.api.common.exception.BadRequestException;
import com.Hospital.api.modules.inpatient.constant.HospitalAdmissionState;
import com.Hospital.api.modules.inpatient.dto.request.UpdateRoomHospitalAdmissionRequest;
import com.Hospital.api.modules.inpatient.entity.Discharge;
import com.Hospital.api.modules.inpatient.entity.HospitalAdmission;
import com.Hospital.api.modules.inpatient.event.DischargeConfirmedEvent;
import com.Hospital.api.modules.inpatient.repository.HospitalAdmissionRepository;
import com.Hospital.api.modules.inpatient.service.impl.HospitalAdmissionServicesImpl;
import com.Hospital.api.modules.notification.constant.StaffNotificationRole;
import com.Hospital.api.modules.notification.constant.StaffNotificationType;
import com.Hospital.api.modules.notification.event.StaffNotificationEvent;
import com.Hospital.api.modules.organization.constant.RoomType;
import com.Hospital.api.modules.organization.entity.Department;
import com.Hospital.api.modules.organization.entity.Room;
import com.Hospital.api.modules.organization.service.IRoomServices;
import com.Hospital.api.modules.patient.entity.PatientProfile;
import com.Hospital.api.modules.pharmacy.entity.Prescription;
import com.Hospital.api.modules.pharmacy.entity.PrescriptionItem;
import com.Hospital.api.modules.staff.constant.NurseType;
import com.Hospital.api.modules.staff.entity.Nurse;
import com.Hospital.api.modules.staff.service.INurseServices;
import com.Hospital.api.modules.staff.service.IDoctorServices;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HospitalAdmissionServiceTest {

    @Mock
    private IRoomServices roomServices;
    @Mock
    private INurseServices nurseServices;
    @Mock
    private IDoctorServices doctorServices;
    @Mock
    private IDischargeServices dischargeServices;
    @Mock
    private HospitalAdmissionRepository hospitalAdmissionRepository;
    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private HospitalAdmissionServicesImpl service;

    private Department department;
    private Nurse nurse;
    private HospitalAdmission admission;
    private Room room;

    @BeforeEach
    void setUp() {
        department = new Department();
        department.setDepartmentId(1);
        nurse = new Nurse();
        nurse.setStaffId(UUID.randomUUID());
        nurse.setDepartment(department);
        nurse.setNurseType(NurseType.INPATIENT_NURSE);

        PatientProfile profile = new PatientProfile();
        profile.setFullName("Nguyễn Văn A");
        room = new Room();
        room.setRoomId(8);
        room.setDepartment(department);
        room.setRoomType(RoomType.TREATMENT_ROOM_STANDARD);
        room.setCapacity(2);
        room.setBeingUsed(1);

        admission = new HospitalAdmission();
        admission.setHospitalAdmissionId(UUID.randomUUID());
        admission.setHospitalAdmissionCode("HA1");
        admission.setDepartment(department);
        admission.setPatientProfile(profile);
        admission.setState(HospitalAdmissionState.WAITING_FOR_TREATMENT);
        when(nurseServices.getNurseByToken("t")).thenReturn(nurse);
    }

    private void givenAdmissionByCode() {
        when(hospitalAdmissionRepository.findByHospitalAdmissionCodeAndDeletedIsFalse("HA1"))
                .thenReturn(Optional.of(admission));
    }

    @Test
    @DisplayName("A bed is assigned from the room re-read under a row lock")
    void assignRoom_locksRoom() {
        givenAdmissionByCode();
        when(roomServices.findRoomByIdForUpdate(8)).thenReturn(room);

        service.updateRoomHospitalAdmission("t", new UpdateRoomHospitalAdmissionRequest(8, "HA1"));

        assertThat(room.getBeingUsed()).isEqualTo(2);
        assertThat(admission.getState()).isEqualTo(HospitalAdmissionState.BEING_TREATED);
        verify(roomServices).saveRoom(room);
        verify(roomServices, never()).findRoomById(8);
    }

    @Test
    @DisplayName("A room that filled up while waiting for the lock is refused")
    void assignRoom_fullAfterLock() {
        givenAdmissionByCode();
        room.setBeingUsed(2);
        when(roomServices.findRoomByIdForUpdate(8)).thenReturn(room);

        assertThatThrownBy(() -> service.updateRoomHospitalAdmission("t", new UpdateRoomHospitalAdmissionRequest(8, "HA1")))
                .isInstanceOf(com.Hospital.api.common.exception.ConflictException.class).hasMessage("Room is full");
        assertThat(room.getBeingUsed()).isEqualTo(2);
        verify(roomServices, never()).saveRoom(any());
        assertThat(admission.getRoom()).isNull();
    }

    private void givenBeingTreated() {
        admission.setState(HospitalAdmissionState.BEING_TREATED);
        admission.setRoom(room);
        when(hospitalAdmissionRepository.findByHospitalAdmissionIdAndDeletedIsFalse(admission.getHospitalAdmissionId()))
                .thenReturn(Optional.of(admission));
        when(dischargeServices.isPaidDischarge(admission)).thenReturn(true);
        when(roomServices.findRoomByIdForUpdate(8)).thenReturn(room);
    }

    @Test
    @DisplayName("Confirming the discharge frees the bed under a lock and announces the discharge")
    void confirmDischarge_freesBedAndPublishes() {
        givenBeingTreated();

        assertThat(service.confirmDischarge("t", admission.getHospitalAdmissionId())).isTrue();

        assertThat(admission.getState()).isEqualTo(HospitalAdmissionState.DISCHARGED);
        assertThat(room.getBeingUsed()).isZero();
        verify(roomServices).saveRoom(room);
        ArgumentCaptor<Object> event = ArgumentCaptor.forClass(Object.class);
        verify(eventPublisher).publishEvent(event.capture());
        assertThat(event.getValue()).isEqualTo(new DischargeConfirmedEvent(admission.getHospitalAdmissionId()));
    }

    @Test
    @DisplayName("The discharge email event is not sent when the fee is unpaid")
    void confirmDischarge_unpaid_noEvent() {
        admission.setState(HospitalAdmissionState.BEING_TREATED);
        when(hospitalAdmissionRepository.findByHospitalAdmissionIdAndDeletedIsFalse(admission.getHospitalAdmissionId()))
                .thenReturn(Optional.of(admission));
        when(dischargeServices.isPaidDischarge(admission)).thenReturn(false);

        assertThatThrownBy(() -> service.confirmDischarge("t", admission.getHospitalAdmissionId()))
                .isInstanceOf(BadRequestException.class);
        verifyNoInteractions(eventPublisher);
        assertThat(admission.getState()).isEqualTo(HospitalAdmissionState.BEING_TREATED);
    }

    @Test
    @DisplayName("Confirming an already discharged admission again sends no second email")
    void confirmDischarge_twice_noSecondEvent() {
        admission.setState(HospitalAdmissionState.DISCHARGED);
        when(hospitalAdmissionRepository.findByHospitalAdmissionIdAndDeletedIsFalse(admission.getHospitalAdmissionId()))
                .thenReturn(Optional.of(admission));

        // A discharged admission is refused by the permission check, so no event can repeat.
        assertThatThrownBy(() -> service.confirmDischarge("t", admission.getHospitalAdmissionId()))
                .isInstanceOf(BadRequestException.class);
        verifyNoInteractions(eventPublisher);
    }

    @Test
    @DisplayName("Confirming a discharge with discharge medicine tells the pharmacist")
    void confirmDischarge_notifiesPharmacist() {
        givenBeingTreated();
        Prescription prescription = new Prescription();
        prescription.setPrescriptionId(UUID.randomUUID());
        prescription.setPrescriptionCode("RX9");
        prescription.setPrescriptionItems(List.of(new PrescriptionItem()));
        Discharge discharge = new Discharge();
        discharge.setPrescription(prescription);
        admission.setDischarge(discharge);

        service.confirmDischarge("t", admission.getHospitalAdmissionId());

        ArgumentCaptor<Object> events = ArgumentCaptor.forClass(Object.class);
        verify(eventPublisher, times(2)).publishEvent(events.capture());
        StaffNotificationEvent notification = (StaffNotificationEvent) events.getAllValues().get(0);
        assertThat(notification.recipientRole()).isEqualTo(StaffNotificationRole.PHARMACIST);
        assertThat(notification.type()).isEqualTo(StaffNotificationType.PRESCRIPTION_READY);
        assertThat(events.getAllValues().get(1)).isInstanceOf(DischargeConfirmedEvent.class);
    }
}
