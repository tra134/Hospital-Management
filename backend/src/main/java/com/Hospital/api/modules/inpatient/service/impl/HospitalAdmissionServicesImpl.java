package com.Hospital.api.modules.inpatient.service.impl;

import com.Hospital.api.modules.payment.constant.Fee;
import com.Hospital.api.modules.inpatient.constant.HospitalAdmissionState;
import com.Hospital.api.modules.staff.constant.NurseType;
import com.Hospital.api.modules.organization.constant.RoomType;
import com.Hospital.api.modules.inpatient.dto.request.HospitalAdmissionDetailsRequest;
import com.Hospital.api.modules.inpatient.dto.request.UpdateRoomHospitalAdmissionRequest;
import com.Hospital.api.modules.inpatient.entity.HospitalAdmission;
import com.Hospital.api.common.dto.PaginationResponse;
import com.Hospital.api.modules.inpatient.dto.response.DoctorHospitalAdmissionResponse;
import com.Hospital.api.modules.staff.entity.Doctor;
import com.Hospital.api.modules.staff.entity.Nurse;
import com.Hospital.api.modules.staff.service.IDoctorServices;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import com.Hospital.api.modules.organization.entity.Room;
import com.Hospital.api.common.exception.BadRequestException;
import com.Hospital.api.common.exception.ConflictException;
import com.Hospital.api.common.exception.NotFoundException;
import com.Hospital.api.modules.inpatient.repository.HospitalAdmissionRepository;
import com.Hospital.api.modules.inpatient.service.IDischargeServices;
import com.Hospital.api.modules.inpatient.service.IHospitalAdmissionServices;
import com.Hospital.api.modules.staff.service.INurseServices;
import com.Hospital.api.modules.organization.service.IRoomServices;
import com.Hospital.api.modules.inpatient.event.DischargeConfirmedEvent;
import com.Hospital.api.modules.notification.constant.StaffNotificationRole;
import com.Hospital.api.modules.notification.constant.StaffNotificationType;
import com.Hospital.api.modules.notification.event.StaffNotificationEvent;
import com.Hospital.api.modules.pharmacy.entity.Prescription;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import static com.Hospital.api.common.util.DateCommon.ZONE;

@Service
public class HospitalAdmissionServicesImpl implements IHospitalAdmissionServices {
    private final IRoomServices roomServices;
    private final INurseServices nurseServices;
    private final IDoctorServices doctorServices;
    private final IDischargeServices dischargeServices;
    private final HospitalAdmissionRepository hospitalAdmissionRepository;
    private final ApplicationEventPublisher eventPublisher;

    public HospitalAdmissionServicesImpl(
            IRoomServices roomServices,
            INurseServices nurseServices,
            IDoctorServices doctorServices,
            IDischargeServices dischargeServices,
            HospitalAdmissionRepository hospitalAdmissionRepository,
            ApplicationEventPublisher eventPublisher
    ) {
        this.roomServices = roomServices;
        this.nurseServices = nurseServices;
        this.doctorServices = doctorServices;
        this.dischargeServices = dischargeServices;
        this.hospitalAdmissionRepository = hospitalAdmissionRepository;
        this.eventPublisher = eventPublisher;
    }

    @Override
    @Transactional
    public boolean updateRoomHospitalAdmission(
            String authorization,
            UpdateRoomHospitalAdmissionRequest request
    ) {
        Nurse nurse = nurseServices.getNurseByToken(authorization);
        Optional<HospitalAdmission> optionalHospitalAdmission = hospitalAdmissionRepository
                .findByHospitalAdmissionCodeAndDeletedIsFalse(
                        request.hospitalAdmissionCode()
                );

        if (optionalHospitalAdmission.isEmpty()) {
            throw new NotFoundException("Hospital admission not found");
        }

        HospitalAdmission hospitalAdmission = optionalHospitalAdmission.get();
        if (hospitalAdmission.getDepartment() != nurse.getDepartment()) {
            throw new BadRequestException("Nurse does not have permission to update this hospital admission");
        }

        if (hospitalAdmission.getState() == HospitalAdmissionState.WAITING_FOR_PAYMENT) {
            throw new BadRequestException("Hospital admission is not payment yet", 10060);
        }

        if (hospitalAdmission.getState() != HospitalAdmissionState.WAITING_FOR_TREATMENT) {
            throw new BadRequestException("Hospital admission is not waiting for treatment", 10061);
        }

        // Row lock: two nurses cannot both see a free bed in the same room.
        Room room = roomServices.findRoomByIdForUpdate(request.roomId());
        if (room.getDepartment() != nurse.getDepartment()) {
            throw new BadRequestException("Nurse does not have permission to update this room");
        }
        if (room.getBeingUsed() != null && room.getBeingUsed() >= room.getCapacity()) {
            throw new ConflictException("Room is full", 10062);
        }

        hospitalAdmission.setRoom(room);
        hospitalAdmission.setRoomFee(
                room.getRoomType() == RoomType.TREATMENT_ROOM_STANDARD
                        ? Fee.STANDARD_ROOM_FEE
                        : Fee.VIP_ROOM_FEE
        );
        hospitalAdmission.setNurse(nurse);
        hospitalAdmission.setAdmissionDate(LocalDate.now(ZONE));
        hospitalAdmission.setState(HospitalAdmissionState.BEING_TREATED);
        hospitalAdmissionRepository.save(hospitalAdmission);

        room.setBeingUsed(room.getBeingUsed() == null ? 1 : room.getBeingUsed() + 1);
        roomServices.saveRoom(room);
        return true;
    }

    @Override
    public HospitalAdmissionDetailsRequest getHospitalAdmissionDetailsRequest(
            String nurseAuthorization,
            String hospitalAdmissionCode
    ) {
        Nurse nurse = nurseServices.getNurseByToken(nurseAuthorization);
        Optional<HospitalAdmission> optionalHospitalAdmission = hospitalAdmissionRepository
                .findByHospitalAdmissionCodeAndDeletedIsFalse(hospitalAdmissionCode);

        if (optionalHospitalAdmission.isEmpty()) {
            throw new NotFoundException("Hospital admission not found");
        }

        HospitalAdmission hospitalAdmission = optionalHospitalAdmission.get();
        if (hospitalAdmission.getDepartment() != nurse.getDepartment()) {
            throw new BadRequestException("Nurse does not have permission to view this hospital admission");
        }

        return HospitalAdmissionDetailsRequest.from(hospitalAdmission);
    }

    @Override
    public List<HospitalAdmission> findByRoomAndStateAndDeletedIsFalse(
            int roomId,
            HospitalAdmissionState state,
            String patientName
    ) {
        Room room = roomServices.findRoomById(roomId);

        return hospitalAdmissionRepository
                .findByRoomAndStateAndPatientProfile_FullNameContainingIgnoreCaseAndDeletedIsFalse(
                        room,
                        state,
                        patientName
                );
    }

    private HospitalAdmission findHospitalAdmissionById(UUID hospitalAdmissionId) {
        Optional<HospitalAdmission> hospitalAdmission = hospitalAdmissionRepository
                .findByHospitalAdmissionIdAndDeletedIsFalse(hospitalAdmissionId);
        if (hospitalAdmission.isEmpty()) {
            throw new NotFoundException("Hospitalization not found", 404);
        }

        return hospitalAdmission.get();
    }

    @Override
    public HospitalAdmission checkNursePermissionForHospitalAdmission(
            String nurseAuthorization,
            UUID hospitalAdmissionId
    ) {
        Nurse nurse = nurseServices.getNurseByToken(nurseAuthorization);
        return checkNursePermissionForHospitalAdmission(nurse, hospitalAdmissionId);
    }

    @Override
    public HospitalAdmission checkNursePermissionForHospitalAdmission(Nurse nurse,
                                                                      UUID hospitalAdmissionId) {
        if (nurse.getNurseType() != NurseType.INPATIENT_NURSE)
            throw new BadRequestException("Permission denied", 403);

        HospitalAdmission hospitalAdmission = findHospitalAdmissionById(hospitalAdmissionId);
        if (hospitalAdmission.getDepartment() != nurse.getDepartment())
            throw new BadRequestException("Permission denied", 403);

        if (hospitalAdmission.getState() == HospitalAdmissionState.DISCHARGED)
            throw new BadRequestException("Hospital admission is discharged", 10063);

        return hospitalAdmission;
    }

    @Override
    @Transactional
    public boolean confirmDischarge(String inpatientNurseAuthorization,
                                    UUID hospitalizationId) {
        HospitalAdmission hospitalAdmission = checkNursePermissionForHospitalAdmission(
                inpatientNurseAuthorization,
                hospitalizationId
        );

        if (hospitalAdmission.getState() == HospitalAdmissionState.DISCHARGED) {
            return true;
        }

        boolean isPaid = dischargeServices.isPaidDischarge(hospitalAdmission);
        if (!isPaid) {
            throw new BadRequestException("Discharge fee is not paid", 400);
        }

        hospitalAdmission.setState(HospitalAdmissionState.DISCHARGED);
        hospitalAdmissionRepository.save(hospitalAdmission);

        Room room = hospitalAdmission.getRoom() == null
                ? null
                : roomServices.findRoomByIdForUpdate(hospitalAdmission.getRoom().getRoomId());
        if (room != null && room.getBeingUsed() != null && room.getBeingUsed() > 0) {
            room.setBeingUsed(room.getBeingUsed() - 1);
            roomServices.saveRoom(room);
        }

        Prescription prescription = hospitalAdmission.getDischarge() == null
                ? null
                : hospitalAdmission.getDischarge().getPrescription();
        if (prescription != null && prescription.getPrescriptionItems() != null
                && prescription.getPrescriptionItems().stream().anyMatch(item -> !item.isDeleted())) {
            eventPublisher.publishEvent(StaffNotificationEvent.toRole(StaffNotificationRole.PHARMACIST, null,
                    StaffNotificationType.PRESCRIPTION_READY, "Đơn thuốc ra viện chờ cấp",
                    "Đơn thuốc " + prescription.getPrescriptionCode() + " của "
                            + hospitalAdmission.getPatientProfile().getFullName(),
                    "PRESCRIPTION", prescription.getPrescriptionId()));
        }

        // The discharge summary is emailed once the discharge is committed, not when it is paid.
        eventPublisher.publishEvent(new DischargeConfirmedEvent(hospitalAdmission.getHospitalAdmissionId()));
        return true;
    }

    @Override
    @Transactional(readOnly = true)
    public PaginationResponse<DoctorHospitalAdmissionResponse> getDoctorHospitalAdmissions(
            String doctorAuthorization,
            HospitalAdmissionState state,
            int page,
            int limit
    ) {
        Doctor doctor = doctorServices.getDoctorByToken(doctorAuthorization);
        var pageable = PageRequest.of(Math.max(page - 1, 0), Math.max(limit, 1));
        Page<HospitalAdmission> result = doctor.isHeadOfDepartment() && doctor.getDepartment() != null
                ? hospitalAdmissionRepository.findByDepartmentAndStateAndDeletedIsFalseOrderByAdmissionDateDesc(
                        doctor.getDepartment(), state, pageable)
                : hospitalAdmissionRepository.findByDoctorAndStateAndDeletedIsFalseOrderByAdmissionDateDesc(
                        doctor, state, pageable);
        return PaginationResponse.<DoctorHospitalAdmissionResponse>builder()
                .page(Math.max(page, 1))
                .limit(Math.max(limit, 1))
                .totalPages(result.getTotalPages())
                .totalItems((int) result.getTotalElements())
                .items(result.getContent().stream().map(DoctorHospitalAdmissionResponse::from).toList())
                .build();
    }
}
