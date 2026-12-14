package com.Hospital.api.modules.inpatient.service.impl;

import com.Hospital.api.common.dto.PaginationResponse;
import com.Hospital.api.common.exception.BadRequestException;
import com.Hospital.api.common.exception.NotFoundException;
import com.Hospital.api.common.util.DateCommon;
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
import com.Hospital.api.modules.inpatient.service.IDepartmentTransferServices;
import com.Hospital.api.modules.notification.constant.StaffNotificationRole;
import com.Hospital.api.modules.notification.constant.StaffNotificationType;
import com.Hospital.api.modules.notification.event.StaffNotificationEvent;
import com.Hospital.api.modules.organization.constant.RoomType;
import com.Hospital.api.modules.organization.entity.Department;
import com.Hospital.api.modules.organization.entity.Room;
import com.Hospital.api.modules.organization.repository.DepartmentRepository;
import com.Hospital.api.modules.organization.service.IRoomServices;
import com.Hospital.api.modules.payment.constant.Fee;
import com.Hospital.api.modules.staff.entity.Doctor;
import com.Hospital.api.modules.staff.entity.Nurse;
import com.Hospital.api.modules.staff.entity.Staff;
import com.Hospital.api.modules.staff.service.IDoctorServices;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Moves an inpatient from one department to another in two steps: a doctor of the current
 * department requests, then the head doctor or head nurse of the receiving department accepts
 * (and picks the room and the doctor) or rejects. Accepting frees the old bed, takes a bed in the
 * new room and re-assigns the admission; the transfer row stays as history.
 */
@Service
public class DepartmentTransferServicesImpl implements IDepartmentTransferServices {
    private static final String REFERENCE_TYPE = "DEPARTMENT_TRANSFER";

    private final DepartmentTransferRepository transferRepository;
    private final HospitalAdmissionRepository hospitalAdmissionRepository;
    private final DepartmentRepository departmentRepository;
    private final IRoomServices roomServices;
    private final IDoctorServices doctorServices;
    private final IAccountServices accountServices;
    private final ApplicationEventPublisher eventPublisher;

    public DepartmentTransferServicesImpl(
            DepartmentTransferRepository transferRepository,
            HospitalAdmissionRepository hospitalAdmissionRepository,
            DepartmentRepository departmentRepository,
            IRoomServices roomServices,
            IDoctorServices doctorServices,
            IAccountServices accountServices,
            ApplicationEventPublisher eventPublisher
    ) {
        this.transferRepository = transferRepository;
        this.hospitalAdmissionRepository = hospitalAdmissionRepository;
        this.departmentRepository = departmentRepository;
        this.roomServices = roomServices;
        this.doctorServices = doctorServices;
        this.accountServices = accountServices;
        this.eventPublisher = eventPublisher;
    }

    @Override
    @Transactional
    public DepartmentTransferResponse requestTransfer(String authorization, CreateDepartmentTransferRequest request) {
        Doctor doctor = currentStaff(authorization, Doctor.class);
        HospitalAdmission admission = hospitalAdmissionRepository
                .findByHospitalAdmissionIdAndDeletedIsFalse(request.hospitalAdmissionId())
                .orElseThrow(() -> new NotFoundException("Hospital admission not found"));

        Department from = admission.getDepartment();
        if (from == null || !from.equals(doctor.getDepartment())) {
            throw new BadRequestException("Permission denied", 403);
        }
        boolean treatingDoctor = admission.getDoctor() != null
                && admission.getDoctor().getStaffId().equals(doctor.getStaffId());
        if (!treatingDoctor && !doctor.isHeadOfDepartment()) {
            throw new BadRequestException("Only the treating doctor or the head doctor can request a transfer", 403);
        }
        if (admission.getState() != HospitalAdmissionState.BEING_TREATED) {
            throw new BadRequestException("Only a patient being treated can be transferred", 10070);
        }
        if (Boolean.TRUE.equals(admission.getPaidDischargeFee())) {
            throw new BadRequestException("Hospital admission has been paid", 10012);
        }
        Department to = departmentRepository.findById(request.toDepartmentId())
                .filter(department -> !department.isDeleted())
                .orElseThrow(() -> new NotFoundException("Department not found"));
        if (to.equals(from)) {
            throw new BadRequestException("The patient is already in this department", 10071);
        }
        if (transferRepository.existsByHospitalAdmissionAndState(admission, DepartmentTransferState.REQUESTED)) {
            throw new BadRequestException("A transfer is already waiting for an answer", 10072);
        }

        DepartmentTransfer transfer = new DepartmentTransfer();
        transfer.setHospitalAdmission(admission);
        transfer.setFromDepartment(from);
        transfer.setToDepartment(to);
        transfer.setRequestedBy(doctor);
        transfer.setFromDoctor(admission.getDoctor());
        transfer.setFromRoom(admission.getRoom());
        transfer.setReason(request.reason());
        transfer.setState(DepartmentTransferState.REQUESTED);
        transfer.setRequestedAt(Instant.now());
        transferRepository.save(transfer);

        String title = "Yêu cầu chuyển khoa";
        String content = patientName(admission) + " (" + admission.getHospitalAdmissionCode() + ") từ khoa "
                + from.getDepartmentName() + ": " + request.reason();
        for (StaffNotificationRole role : List.of(StaffNotificationRole.HEAD_NURSE, StaffNotificationRole.HEAD_DOCTOR)) {
            eventPublisher.publishEvent(StaffNotificationEvent.toRole(role, to.getDepartmentId(),
                    StaffNotificationType.DEPARTMENT_TRANSFER_REQUESTED, title, content, REFERENCE_TYPE,
                    transfer.getDepartmentTransferId()));
        }
        return DepartmentTransferResponse.from(transfer);
    }

    @Override
    @Transactional
    public DepartmentTransferResponse acceptTransfer(String authorization, UUID departmentTransferId,
                                                     AcceptDepartmentTransferRequest request) {
        Staff responder = currentHead(authorization);
        DepartmentTransfer transfer = findRequestedTransfer(departmentTransferId, responder);
        HospitalAdmission admission = transfer.getHospitalAdmission();
        if (admission.isDeleted() || admission.getState() != HospitalAdmissionState.BEING_TREATED
                || admission.getRoom() == null) {
            throw new BadRequestException("The patient can no longer be transferred", 10070);
        }
        Department to = transfer.getToDepartment();

        Doctor newDoctor = resolveNewDoctor(responder, request.doctorId(), to);

        // Lock both rooms in id order, so two transfers in opposite directions cannot deadlock.
        Room oldRoom = admission.getRoom();
        Room newRoom;
        if (request.roomId() < oldRoom.getRoomId()) {
            newRoom = roomServices.findRoomByIdForUpdate(request.roomId());
            oldRoom = roomServices.findRoomByIdForUpdate(oldRoom.getRoomId());
        } else {
            oldRoom = roomServices.findRoomByIdForUpdate(oldRoom.getRoomId());
            newRoom = request.roomId() == oldRoom.getRoomId()
                    ? oldRoom
                    : roomServices.findRoomByIdForUpdate(request.roomId());
        }
        requireTreatmentRoomWithBed(newRoom, to);

        LocalDate today = LocalDate.now(DateCommon.ZONE);
        transfer.setPreviousRoomStartDate(admission.getCurrentRoomStartDate());
        transfer.setPreviousRoomFee(admission.getRoomFee());
        transfer.setPreviousRoomType(oldRoom.getRoomType());
        transfer.setTransferDate(today);
        transfer.setFromDoctor(admission.getDoctor());
        transfer.setFromRoom(oldRoom);
        transfer.setToRoom(newRoom);
        transfer.setToDoctor(newDoctor);
        transfer.setRespondedBy(responder);
        transfer.setRespondedAt(Instant.now());
        transfer.setState(DepartmentTransferState.ACCEPTED);
        transferRepository.save(transfer);

        // Free the old bed, take the new one.
        oldRoom.setBeingUsed(Math.max(0, oldRoom.getBeingUsed() == null ? 0 : oldRoom.getBeingUsed() - 1));
        roomServices.saveRoom(oldRoom);
        newRoom.setBeingUsed((newRoom.getBeingUsed() == null ? 0 : newRoom.getBeingUsed()) + 1);
        roomServices.saveRoom(newRoom);

        admission.setDepartment(to);
        admission.setDoctor(newDoctor);
        admission.setDoctorName(newDoctor.getFullName());
        admission.setRoom(newRoom);
        admission.setRoomFee(newRoom.getRoomType() == RoomType.TREATMENT_ROOM_STANDARD
                ? Fee.STANDARD_ROOM_FEE
                : Fee.VIP_ROOM_FEE);
        admission.setNurse(responder instanceof Nurse nurse ? nurse : null);
        hospitalAdmissionRepository.save(admission);

        notifyRequester(transfer, StaffNotificationType.DEPARTMENT_TRANSFER_ACCEPTED, "Chuyển khoa được chấp nhận",
                patientName(admission) + " đã chuyển sang khoa " + to.getDepartmentName()
                        + ", phòng " + newRoom.getRoomName());
        return DepartmentTransferResponse.from(transfer);
    }

    @Override
    @Transactional
    public DepartmentTransferResponse rejectTransfer(String authorization, UUID departmentTransferId,
                                                     RejectDepartmentTransferRequest request) {
        Staff responder = currentHead(authorization);
        DepartmentTransfer transfer = findRequestedTransfer(departmentTransferId, responder);

        transfer.setRejectReason(request.reason());
        transfer.setRespondedBy(responder);
        transfer.setRespondedAt(Instant.now());
        transfer.setState(DepartmentTransferState.REJECTED);
        transferRepository.save(transfer);

        HospitalAdmission admission = transfer.getHospitalAdmission();
        notifyRequester(transfer, StaffNotificationType.DEPARTMENT_TRANSFER_REJECTED, "Chuyển khoa bị từ chối",
                patientName(admission) + " không được chuyển sang khoa "
                        + transfer.getToDepartment().getDepartmentName() + ": " + request.reason());
        return DepartmentTransferResponse.from(transfer);
    }

    @Override
    @Transactional(readOnly = true)
    public PaginationResponse<DepartmentTransferResponse> getIncomingTransfers(
            String authorization, DepartmentTransferState state, int page, int limit) {
        Department department = departmentOf(currentStaff(authorization, Staff.class));
        Pageable pageable = pageable(page, limit);
        Page<DepartmentTransfer> result = state == null
                ? transferRepository.findByToDepartmentOrderByRequestedAtDesc(department, pageable)
                : transferRepository.findByToDepartmentAndStateOrderByRequestedAtDesc(department, state, pageable);
        return toPage(result, page, limit);
    }

    @Override
    @Transactional(readOnly = true)
    public PaginationResponse<DepartmentTransferResponse> getOutgoingTransfers(
            String authorization, DepartmentTransferState state, int page, int limit) {
        Department department = departmentOf(currentStaff(authorization, Staff.class));
        Pageable pageable = pageable(page, limit);
        Page<DepartmentTransfer> result = state == null
                ? transferRepository.findByFromDepartmentOrderByRequestedAtDesc(department, pageable)
                : transferRepository.findByFromDepartmentAndStateOrderByRequestedAtDesc(department, state, pageable);
        return toPage(result, page, limit);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DepartmentTransferResponse> getTransferHistory(String authorization, UUID hospitalAdmissionId) {
        Department department = departmentOf(currentStaff(authorization, Staff.class));
        HospitalAdmission admission = hospitalAdmissionRepository
                .findByHospitalAdmissionIdAndDeletedIsFalse(hospitalAdmissionId)
                .orElseThrow(() -> new NotFoundException("Hospital admission not found"));
        List<DepartmentTransfer> transfers = transferRepository.findByHospitalAdmissionOrderByRequestedAtAsc(admission);

        // Staff of the current department, or of any department the patient came from or was sent to.
        boolean involved = department.equals(admission.getDepartment())
                || transfers.stream().anyMatch(t -> department.equals(t.getFromDepartment())
                || department.equals(t.getToDepartment()));
        if (!involved) {
            throw new BadRequestException("Permission denied", 403);
        }
        return transfers.stream().map(DepartmentTransferResponse::from).toList();
    }

    // ---- helpers ----

    private DepartmentTransfer findRequestedTransfer(UUID departmentTransferId, Staff responder) {
        DepartmentTransfer transfer = transferRepository.findById(departmentTransferId)
                .orElseThrow(() -> new NotFoundException("Department transfer not found"));
        if (!transfer.getToDepartment().equals(departmentOf(responder))) {
            throw new BadRequestException("Only the receiving department can answer this transfer", 403);
        }
        if (transfer.getState() != DepartmentTransferState.REQUESTED) {
            throw new BadRequestException("Department transfer has already been answered", 10073);
        }
        return transfer;
    }

    private Doctor resolveNewDoctor(Staff responder, UUID doctorId, Department to) {
        Doctor doctor;
        if (doctorId != null) {
            doctor = doctorServices.getDoctorById(doctorId);
        } else if (responder instanceof Doctor head) {
            doctor = head;
        } else {
            throw new BadRequestException("Doctor id is required", 400);
        }
        if (doctor.isDeleted() || !to.equals(doctor.getDepartment())) {
            throw new BadRequestException("The doctor does not belong to the receiving department", 400);
        }
        return doctor;
    }

    private void requireTreatmentRoomWithBed(Room room, Department to) {
        if (room.isDeleted() || !to.equals(room.getDepartment())) {
            throw new BadRequestException("The room does not belong to the receiving department", 400);
        }
        if (room.getRoomType() != RoomType.TREATMENT_ROOM_STANDARD && room.getRoomType() != RoomType.TREATMENT_ROOM_VIP) {
            throw new BadRequestException("The room is not a treatment room", 400);
        }
        int used = room.getBeingUsed() == null ? 0 : room.getBeingUsed();
        int capacity = room.getCapacity() == null ? 0 : room.getCapacity();
        if (used >= capacity) {
            throw new BadRequestException("Room is full", 10062);
        }
    }

    private void notifyRequester(DepartmentTransfer transfer, StaffNotificationType type, String title, String content) {
        if (transfer.getRequestedBy() == null) {
            return;
        }
        eventPublisher.publishEvent(StaffNotificationEvent.toStaff(transfer.getRequestedBy().getStaffId(), type,
                title, content, REFERENCE_TYPE, transfer.getDepartmentTransferId()));
    }

    private static String patientName(HospitalAdmission admission) {
        return admission.getPatientProfile() == null ? "Bệnh nhân" : admission.getPatientProfile().getFullName();
    }

    /** The signed-in staff member, which must be of the given kind (Staff.class accepts any). */
    private <T extends Staff> T currentStaff(String authorization, Class<T> type) {
        Account account = accountServices.findAccountByToken(authorization);
        if (account == null) {
            throw new BadRequestException("Invalid token", 401);
        }
        Staff staff = account.getStaff();
        if (!type.isInstance(staff)) {
            throw new BadRequestException("Permission denied", 403);
        }
        return type.cast(staff);
    }

    /** A head doctor or head nurse. */
    private Staff currentHead(String authorization) {
        Staff staff = currentStaff(authorization, Staff.class);
        boolean head = staff instanceof Doctor doctor ? doctor.isHeadOfDepartment()
                : staff instanceof Nurse nurse && nurse.isHeadOfDepartment();
        if (!head) {
            throw new BadRequestException("Only the head doctor or head nurse can answer a transfer", 403);
        }
        return staff;
    }

    private Department departmentOf(Staff staff) {
        Department department = staff instanceof Doctor doctor ? doctor.getDepartment()
                : staff instanceof Nurse nurse ? nurse.getDepartment() : null;
        if (department == null) {
            throw new BadRequestException("Permission denied", 403);
        }
        return department;
    }

    private static Pageable pageable(int page, int limit) {
        return PageRequest.of(Math.max(page - 1, 0), Math.max(limit, 1));
    }

    private static PaginationResponse<DepartmentTransferResponse> toPage(Page<DepartmentTransfer> result,
                                                                         int page, int limit) {
        return PaginationResponse.<DepartmentTransferResponse>builder()
                .page(Math.max(page, 1))
                .limit(Math.max(limit, 1))
                .totalPages(result.getTotalPages())
                .totalItems((int) result.getTotalElements())
                .items(result.getContent().stream().map(DepartmentTransferResponse::from).toList())
                .build();
    }
}
