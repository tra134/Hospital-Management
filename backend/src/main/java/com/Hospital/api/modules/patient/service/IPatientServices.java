package com.Hospital.api.modules.patient.service;

import com.Hospital.api.modules.patient.dto.request.FindPatientCodeRequest;
import com.Hospital.api.modules.patient.entity.Patient;
import com.Hospital.api.modules.patient.dto.response.FilteredPatientsResponse;
import com.Hospital.api.modules.patient.dto.response.PatientResponse;
import com.Hospital.api.modules.patient.entity.PatientProfile;

import java.util.UUID;

public interface IPatientServices {
    Patient createPatient(String identityNumber,
                          PatientProfile patientProfile);

    Patient findPatientByIdentityNumber(String identityNumber);

    FilteredPatientsResponse getPaginationFilteredPatients(
            String search,
            int page,
            int limit
    );

    PatientResponse getPatientById(UUID patientId);

    Patient findPatientByPatientCode(String patientCode);
}