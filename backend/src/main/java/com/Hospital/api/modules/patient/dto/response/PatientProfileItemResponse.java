package com.Hospital.api.modules.patient.dto.response;

import java.time.LocalDate;
import com.Hospital.api.common.constant.Gender;
import com.Hospital.api.modules.patient.entity.PatientProfile;

import java.util.Optional;
import java.util.UUID;

public record PatientProfileItemResponse(
        UUID patientProfileId,
        String fullName,
        LocalDate dateOfBirth,
        String phoneNumber,
        String identityNumber,
        Gender gender,
        String nationName,
        String provinceName,
        String districtName,
        String wardName,
        String streetName,
        String email,
        String patientCode,
        UUID patientId
) {
    public static PatientProfileItemResponse from(PatientProfile patientProfile) {
        return build(patientProfile, true);
    }

    /** Same as {@link #from} but with the full phone number, for staff-facing endpoints. */
    public static PatientProfileItemResponse unmasked(PatientProfile patientProfile) {
        return build(patientProfile, false);
    }

    private static PatientProfileItemResponse build(PatientProfile patientProfile, boolean maskPhone) {
        return new PatientProfileItemResponse(
                patientProfile.getPatientProfileId(),
                patientProfile.getFullName(),
                patientProfile.getDateOfBirth(),
                maskPhone ? maskPhoneNumber(patientProfile.getPhoneNumber()) : patientProfile.getPhoneNumber(),
                patientProfile.getIdentityNumber(),
                patientProfile.getGender(),
                Optional.ofNullable(patientProfile.getNation())
                        .map(nation -> nation.getNationName())
                        .orElse(null),
                resolveProvinceName(patientProfile),
                resolveDistrictName(patientProfile),
                Optional.ofNullable(patientProfile.getWard())
                        .map(ward -> ward.getWardName())
                        .orElse(null),
                patientProfile.getStreetName(),
                patientProfile.getEmail(),
                patientProfile.getPatient() != null ? patientProfile.getPatient().getPatientCode() : null,
                patientProfile.getPatient() != null ? patientProfile.getPatient().getPatientId() : null
        );
    }

    private static String maskPhoneNumber(String phoneNumber) {
        if (phoneNumber == null || phoneNumber.length() < 4) {
            return phoneNumber;
        }
        String lastDigits = phoneNumber.substring(phoneNumber.length() - 4);
        return "*******" + lastDigits;
    }

    private static String resolveProvinceName(PatientProfile patientProfile) {
        return Optional.ofNullable(patientProfile.getWard())
                .map(ward -> ward.getDistrict())
                .map(district -> district.getProvince())
                .map(province -> province.getProvinceName())
                .orElse(null);
    }

    private static String resolveDistrictName(PatientProfile patientProfile) {
        return Optional.ofNullable(patientProfile.getWard())
                .map(ward -> ward.getDistrict())
                .map(district -> district.getDistrictName())
                .orElse(null);
    }
}