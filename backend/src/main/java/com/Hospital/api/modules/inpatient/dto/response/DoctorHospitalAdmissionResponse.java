package com.Hospital.api.modules.inpatient.dto.response;

import com.Hospital.api.modules.inpatient.constant.HospitalAdmissionState;
import com.Hospital.api.modules.inpatient.entity.HospitalAdmission;

import java.time.LocalDate;
import java.util.UUID;

/** One row of the doctor's inpatient list, enough to open the department transfer screen. */
public record DoctorHospitalAdmissionResponse(
        UUID hospitalAdmissionId,
        String hospitalAdmissionCode,
        String patientName,
        String patientCode,
        LocalDate admissionDate,
        HospitalAdmissionState state,
        String diagnosis,
        String departmentName,
        String roomName,
        String doctorName
) {
    public static DoctorHospitalAdmissionResponse from(HospitalAdmission admission) {
        var profile = admission.getPatientProfile();
        var patient = profile != null ? profile.getPatient() : null;
        return new DoctorHospitalAdmissionResponse(
                admission.getHospitalAdmissionId(),
                admission.getHospitalAdmissionCode(),
                profile != null ? profile.getFullName() : null,
                patient != null ? patient.getPatientCode() : null,
                admission.getAdmissionDate(),
                admission.getState(),
                admission.getDiagnosis(),
                admission.getDepartment() != null ? admission.getDepartment().getDepartmentName() : null,
                admission.getRoom() != null ? admission.getRoom().getRoomName() : null,
                admission.getDoctorName()
        );
    }
}
