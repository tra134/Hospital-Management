package com.Hospital.api.modules.inpatient.dto.response;

import com.Hospital.api.modules.inpatient.constant.DepartmentTransferState;
import com.Hospital.api.modules.inpatient.entity.DepartmentTransfer;
import com.Hospital.api.modules.inpatient.entity.HospitalAdmission;
import com.Hospital.api.modules.organization.entity.Department;
import com.Hospital.api.modules.organization.entity.Room;
import com.Hospital.api.modules.staff.entity.Staff;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record DepartmentTransferResponse(
        UUID departmentTransferId,
        UUID hospitalAdmissionId,
        String hospitalAdmissionCode,
        String patientName,
        DepartmentTransferState state,
        Integer fromDepartmentId,
        String fromDepartmentName,
        Integer toDepartmentId,
        String toDepartmentName,
        String reason,
        String rejectReason,
        String requestedByName,
        String fromDoctorName,
        String toDoctorName,
        String fromRoomName,
        String toRoomName,
        String respondedByName,
        Instant requestedAt,
        Instant respondedAt,
        LocalDate transferDate
) {
    public static DepartmentTransferResponse from(DepartmentTransfer transfer) {
        HospitalAdmission admission = transfer.getHospitalAdmission();
        Department from = transfer.getFromDepartment();
        Department to = transfer.getToDepartment();
        return new DepartmentTransferResponse(
                transfer.getDepartmentTransferId(),
                admission.getHospitalAdmissionId(),
                admission.getHospitalAdmissionCode(),
                admission.getPatientProfile() == null ? null : admission.getPatientProfile().getFullName(),
                transfer.getState(),
                from == null ? null : from.getDepartmentId(),
                from == null ? null : from.getDepartmentName(),
                to == null ? null : to.getDepartmentId(),
                to == null ? null : to.getDepartmentName(),
                transfer.getReason(),
                transfer.getRejectReason(),
                name(transfer.getRequestedBy()),
                name(transfer.getFromDoctor()),
                name(transfer.getToDoctor()),
                roomName(transfer.getFromRoom()),
                roomName(transfer.getToRoom()),
                name(transfer.getRespondedBy()),
                transfer.getRequestedAt(),
                transfer.getRespondedAt(),
                transfer.getTransferDate()
        );
    }

    private static String name(Staff staff) {
        return staff == null ? null : staff.getFullName();
    }

    private static String roomName(Room room) {
        return room == null ? null : room.getRoomName();
    }
}
