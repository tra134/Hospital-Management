package com.Hospital.api.modules.patient.dto.response;

import com.Hospital.api.modules.examination.dto.response.MedicalRecordResponse;
import java.time.LocalDate;
import com.Hospital.api.common.constant.Gender;
import com.Hospital.api.modules.examination.entity.MedicalExaminationRecord;
import com.Hospital.api.modules.patient.entity.PatientProfile;
import com.Hospital.api.modules.address.entity.Ward;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public record PatientProfileResponse(
        UUID patientProfileId,
        String fullName,
        String identityNumber,
        String phoneNumber,
        String email,
        String address,
        Gender gender,
        String nation,
        LocalDate dateOfBirth,
        boolean deleted,
        List<MedicalRecordResponse> medicalRecords
) {
    /** Full detail view — for the patient's own profile screen or full admin lookup. */
    public static PatientProfileResponse detailed(PatientProfile patientProfile) {
        return new PatientProfileResponse(
                patientProfile.getPatientProfileId(),
                patientProfile.getFullName(),
                patientProfile.getIdentityNumber(),
                patientProfile.getPhoneNumber(),
                patientProfile.getEmail(),
                buildFullAddress(patientProfile),
                patientProfile.getGender(),
                resolveNationName(patientProfile),
                patientProfile.getDateOfBirth(),
                patientProfile.isDeleted(),
                toMedicalRecords(patientProfile.getMedicalExaminationRecords())
        );
    }

    /** Summary view — for list screens where full identity/medical detail isn't needed. */
    public static PatientProfileResponse summary(PatientProfile patientProfile) {
        return new PatientProfileResponse(
                patientProfile.getPatientProfileId(),
                patientProfile.getFullName(),
                null,
                patientProfile.getPhoneNumber(),
                null,
                buildShortAddress(patientProfile),
                null,
                null,
                patientProfile.getDateOfBirth(),
                patientProfile.isDeleted(),
                List.of()
        );
    }

    private static List<MedicalRecordResponse> toMedicalRecords(List<MedicalExaminationRecord> records) {
        if (records == null) {
            return List.of();
        }

        return records.stream()
                .map(record->MedicalRecordResponse.from(record,List.of()))
                .toList();
    }

    private static String resolveNationName(PatientProfile patientProfile) {
        return Optional.ofNullable(patientProfile.getNation())
                .map(nation -> nation.getNationName())
                .orElse(null);
    }

    private static String buildFullAddress(PatientProfile patientProfile) {
        Ward ward = patientProfile.getWard();
        if (ward == null) {
            return patientProfile.getStreetName();
        }
        return String.format("%s, %s, %s, %s",
                patientProfile.getStreetName(),
                ward.getWardName(),
                Optional.ofNullable(ward.getDistrict()).map(d -> d.getDistrictName()).orElse(""),
                Optional.ofNullable(ward.getDistrict())
                        .map(d -> d.getProvince())
                        .map(p -> p.getProvinceName())
                        .orElse("")
        );
    }

    private static String buildShortAddress(PatientProfile patientProfile) {
        Ward ward = patientProfile.getWard();
        if (ward == null || ward.getDistrict() == null) {
            return null;
        }
        return String.format("%s, %s",
                ward.getDistrict().getDistrictName(),
                Optional.ofNullable(ward.getDistrict().getProvince())
                        .map(p -> p.getProvinceName())
                        .orElse("")
        );
    }
}