package com.Hospital.api.services;

import com.Hospital.api.dto.request.FindPatientCodeRequest;
import com.Hospital.api.entity.Patient;
import com.Hospital.api.dto.response.admin.FilteredPatientsResponse;
import com.Hospital.api.dto.response.admin.PatientResponse;
import com.Hospital.api.entity.PatientProfile;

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