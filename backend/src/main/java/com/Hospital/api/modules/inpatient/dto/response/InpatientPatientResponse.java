package com.Hospital.api.modules.inpatient.dto.response;

import com.Hospital.api.common.constant.Gender;
import com.Hospital.api.modules.address.entity.District;
import com.Hospital.api.modules.inpatient.entity.HospitalAdmission;
import com.Hospital.api.modules.patient.entity.Patient;
import com.Hospital.api.modules.patient.entity.PatientProfile;
import com.Hospital.api.modules.address.entity.Province;
import com.Hospital.api.modules.address.entity.Ward;

import java.time.LocalDate;
import java.util.UUID;

public record InpatientPatientResponse(
        UUID hospitalAdmissionId,
        String patientCode,
        String patientName,
        Gender patientGender,
        LocalDate patientBirthDate,
        LocalDate admissionDate,
        String streetName,
        String wardName,
        String districtName,
        String provinceName
) {
    public static InpatientPatientResponse from(HospitalAdmission hospitalAdmission) {
        PatientProfile patientProfile = hospitalAdmission.getPatientProfile();
        Patient patient = patientProfile != null ? patientProfile.getPatient() : null;
        Ward ward = patientProfile != null ? patientProfile.getWard() : null;
        District district = ward != null ? ward.getDistrict() : null;
        Province province = district != null ? district.getProvince() : null;

        return new InpatientPatientResponse(
                hospitalAdmission.getHospitalAdmissionId(),
                patient != null ? patient.getPatientCode() : null,
                patientProfile != null ? patientProfile.getFullName() : null,
                patientProfile != null ? patientProfile.getGender() : null,
                patientProfile != null ? patientProfile.getDateOfBirth() : null,
                hospitalAdmission.getAdmissionDate(),
                patientProfile != null ? patientProfile.getStreetName() : null,
                ward != null ? ward.getWardName() : null,
                district != null ? district.getDistrictName() : null,
                province != null ? province.getProvinceName() : null
        );
    }
}