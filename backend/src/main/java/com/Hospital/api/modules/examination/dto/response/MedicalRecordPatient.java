package com.Hospital.api.modules.examination.dto.response;

import com.Hospital.api.common.constant.Gender;
import com.Hospital.api.modules.address.entity.District;
import com.Hospital.api.modules.address.entity.Province;
import com.Hospital.api.modules.address.entity.Ward;
import com.Hospital.api.modules.patient.entity.PatientProfile;

import java.time.LocalDate;

/** Patient details a doctor sees at the top of a medical record. */
public record MedicalRecordPatient(
        String fullName,
        Gender gender,
        LocalDate dateOfBirth,
        String address,
        String street,
        String ward,
        String district,
        String province,
        String nationality,
        String phoneNumber,
        String patientCode
) {
    public static MedicalRecordPatient from(PatientProfile profile, String patientCode) {
        Ward ward = profile.getWard();
        District district = ward != null ? ward.getDistrict() : null;
        Province province = district != null ? district.getProvince() : null;
        String provinceName = province != null ? province.getProvinceName() : null;

        return new MedicalRecordPatient(
                profile.getFullName(),
                profile.getGender(),
                profile.getDateOfBirth(),
                provinceName,
                profile.getStreetName(),
                ward != null ? ward.getWardName() : null,
                district != null ? district.getDistrictName() : null,
                provinceName,
                profile.getNation() != null ? profile.getNation().getNationName() : null,
                profile.getPhoneNumber(),
                patientCode
        );
    }
}
