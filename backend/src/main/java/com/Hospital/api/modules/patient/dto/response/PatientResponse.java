package com.Hospital.api.modules.patient.dto.response;

import com.Hospital.api.modules.patient.dto.response.PatientProfileResponse;
import com.Hospital.api.common.constant.Gender;
import com.Hospital.api.modules.patient.entity.Patient;

import java.time.LocalDate;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public record PatientResponse(
        UUID patientId,
        String patientCode,
        String fullName,
        String identityNumber,
        String phoneNumber,
        Gender gender,
        LocalDate dateOfBirth,
        boolean deleted,
        List<PatientProfileResponse> patientProfiles
) {
    public static PatientResponse from(Patient patient) {
        List<PatientProfileResponse> profiles = Optional.ofNullable(patient.getPatientProfiles())
                .orElse(List.of())
                .stream()
                .map(PatientProfileResponse::detailed)
                .toList();

        return new PatientResponse(
                patient.getPatientId(),
                patient.getPatientCode(),
                patient.getFullName(),
                patient.getIdentityNumber(),
                patient.getPhoneNumber(),
                patient.getGender(),
                patient.getDateOfBirth(),
                patient.isDeleted(),
                profiles
        );
    }
}