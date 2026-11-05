package com.Hospital.api.dto.response;

import com.Hospital.api.dto.response.MedicalTestResponse;
import com.Hospital.api.dto.response.admin.PatientProfileResponse;
import com.Hospital.api.entity.MedicalTest;
import com.Hospital.api.entity.PatientProfile;

public record PatientMedicalTestDetailsResponse(
        PatientProfileResponse patientProfile,
        MedicalTestResponse medicalTest
) {
    public static PatientMedicalTestDetailsResponse from(PatientProfile patientProfile,
                                                         MedicalTest medicalTest) {
        return new PatientMedicalTestDetailsResponse(
                PatientProfileResponse.detailed(patientProfile),
                MedicalTestResponse.from(medicalTest)
        );
    }
}