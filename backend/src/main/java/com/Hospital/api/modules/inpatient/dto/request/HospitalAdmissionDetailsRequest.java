package com.Hospital.api.modules.inpatient.dto.request;

import java.time.Instant;
import com.Hospital.api.modules.staff.constant.Degree;
import com.Hospital.api.common.constant.Gender;
import com.Hospital.api.modules.inpatient.constant.HospitalAdmissionState;
import com.Hospital.api.modules.address.entity.District;
import com.Hospital.api.modules.staff.entity.Doctor;
import com.Hospital.api.modules.inpatient.entity.HospitalAdmission;
import com.Hospital.api.modules.patient.entity.Patient;
import com.Hospital.api.modules.patient.entity.PatientProfile;
import com.Hospital.api.modules.address.entity.Province;
import com.Hospital.api.modules.address.entity.Ward;

import java.time.LocalDate;
import java.util.Date;
import java.util.UUID;

public record HospitalAdmissionDetailsRequest(
        UUID hospitalAdmissionId,
        String hospitalAdmissionCode,
        String patientName,
        String patientCode,
        Gender patientGender,
        LocalDate patientDateOfBirth,
        String district,
        String province,
        UUID doctorId,
        String doctorName,
        Degree doctorDegree,
        String diagnosis,
        String symptom,
        LocalDate admissionDate,
        Instant createdDate,
        boolean paid
) {
    public static HospitalAdmissionDetailsRequest from(HospitalAdmission admission) {
        PatientProfile profile = admission.getPatientProfile();
        Patient patient = profile != null ? profile.getPatient() : null;
        Ward ward = profile != null ? profile.getWard() : null;
        District district = ward != null ? ward.getDistrict() : null;
        Province province = district != null ? district.getProvince() : null;

        Doctor doctor = admission.getDoctor();

        return new HospitalAdmissionDetailsRequest(
                admission.getHospitalAdmissionId(),
                admission.getHospitalAdmissionCode(),
                profile != null ? profile.getFullName() : null,
                patient != null ? patient.getPatientCode() : null,
                profile != null ? profile.getGender() : null,
                profile != null ? profile.getDateOfBirth() : null,
                district != null ? district.getDistrictName() : null,
                province != null ? province.getProvinceName() : null,
                doctor != null ? doctor.getStaffId() : null,
                doctor != null ? doctor.getFullName() : null,
                doctor != null ? doctor.getDegree() : null,
                admission.getDiagnosis(),
                admission.getSymptom(),
                admission.getAdmissionDate(),
                admission.getCreatedAt(),
                admission.getState() == HospitalAdmissionState.WAITING_FOR_TREATMENT
        );
    }
}
