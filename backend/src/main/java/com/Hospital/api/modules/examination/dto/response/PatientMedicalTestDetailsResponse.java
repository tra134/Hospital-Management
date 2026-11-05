package com.Hospital.api.modules.examination.dto.response;

import com.Hospital.api.modules.examination.dto.response.MedicalTestResponse;
import com.Hospital.api.modules.patient.dto.response.PatientProfileResponse;
import com.Hospital.api.modules.examination.entity.MedicalTest;
import com.Hospital.api.modules.patient.entity.PatientProfile;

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