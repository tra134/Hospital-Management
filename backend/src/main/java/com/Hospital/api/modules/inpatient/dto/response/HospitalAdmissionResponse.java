package com.Hospital.api.modules.inpatient.dto.response;

import com.Hospital.api.common.constant.Gender;
import com.Hospital.api.modules.organization.entity.Department;
import com.Hospital.api.modules.inpatient.entity.Discharge;
import com.Hospital.api.modules.address.entity.District;
import com.Hospital.api.modules.staff.entity.Doctor;
import com.Hospital.api.modules.inpatient.entity.HospitalAdmission;
import com.Hospital.api.modules.patient.entity.Patient;
import com.Hospital.api.modules.patient.entity.PatientProfile;
import com.Hospital.api.modules.address.entity.Province;
import com.Hospital.api.modules.organization.entity.Room;
import com.Hospital.api.modules.address.entity.Ward;

import java.time.LocalDate;
import java.util.UUID;

public record HospitalAdmissionResponse(
        UUID hospitalAdmissionId,
        String hospitalAdmissionCode,
        LocalDate admissionDate,

        String patientName,
        String patientCode,
        Gender patientGender,
        LocalDate patientBirthDate,

        String underlyingDisease,
        String allergy,

        String streetName,
        String wardName,
        String districtName,
        String provinceName,

        String departmentName,
        String roomName,

        boolean dischargePaid,

        String dischargeDoctorName,
        String dischargeSummary
) {
    public static HospitalAdmissionResponse from(HospitalAdmission admission) {
        PatientProfile profile = admission.getPatientProfile();
        Patient patient = profile != null ? profile.getPatient() : null;
        Ward ward = profile != null ? profile.getWard() : null;
        District district = ward != null ? ward.getDistrict() : null;
        Province province = district != null ? district.getProvince() : null;

        Department department = admission.getDepartment();
        Room room = admission.getRoom();

        Discharge discharge = admission.getDischarge();
        Doctor dischargeDoctor = discharge != null ? discharge.getDoctor() : null;

        return new HospitalAdmissionResponse(
                admission.getHospitalAdmissionId(),
                admission.getHospitalAdmissionCode(),
                admission.getAdmissionDate(),

                profile != null ? profile.getFullName() : null,
                patient != null ? patient.getPatientCode() : null,
                profile != null ? profile.getGender() : null,
                profile != null ? profile.getDateOfBirth() : null,

                admission.getUnderlyingDisease(),
                admission.getHistoryOfAllergy(),

                profile != null ? profile.getStreetName() : null,
                ward != null ? ward.getWardName() : null,
                district != null ? district.getDistrictName() : null,
                province != null ? province.getProvinceName() : null,

                department != null ? department.getDepartmentName() : null,
                room != null ? room.getRoomName() : null,

                Boolean.TRUE.equals(admission.getPaidDischargeFee()),

                dischargeDoctor != null ? dischargeDoctor.getFullName() : null,
                discharge != null ? discharge.getDischargeSummary() : null
        );
    }
}