package com.Hospital.api.modules.patient.service;

import com.Hospital.api.modules.patient.dto.request.AddPatientProfileRequest;
import com.Hospital.api.modules.patient.dto.request.CreatePatientProfileRequest;
import com.Hospital.api.modules.patient.dto.request.FindPatientCodeRequest;
import com.Hospital.api.modules.patient.dto.request.NurseCreatePatientProfileRequest;
import com.Hospital.api.modules.patient.dto.request.NurseUpdatePatientProfileRequest;
import com.Hospital.api.modules.patient.dto.request.SendOTPPatientProfileRequest;
import com.Hospital.api.modules.patient.dto.response.PatientProfileItemResponse;
import com.Hospital.api.modules.patient.dto.response.PatientProfileResponse;
import com.Hospital.api.modules.patient.entity.PatientProfile;

import java.util.List;
import java.util.UUID;

public interface IPatientProfileServices {
    PatientProfile createPatientProfile(String token, CreatePatientProfileRequest request);

    PatientProfileItemResponse updatePatientProfile(String token,
                                                    UUID patientProfileId,
                                                    CreatePatientProfileRequest request);

    List<PatientProfileItemResponse> getActivePatientProfile(String token);

    boolean deletePatientProfile(String token, UUID patientProfileId);

    boolean deletePatientProfileAdmin(UUID patientProfileId);

    PatientProfile restorePatientProfileAdmin(UUID patientProfileId);

    PatientProfileResponse getPatientProfileByIdAdmin(UUID patientProfileId);

    PatientProfile getPatientProfileById(String token, UUID patientProfileId);

    List<PatientProfileItemResponse> searchPatientProfiles(String patientName, String identityNumber);

    PatientProfileItemResponse nurseUpdatePatientProfile(NurseUpdatePatientProfileRequest request);

    PatientProfileItemResponse nurseCreatePatientProfile(NurseCreatePatientProfileRequest request);

    List<PatientProfileItemResponse> patientSearchByPatientCode(String patientCode);

    PatientProfileItemResponse addPatientProfile(String authorization, AddPatientProfileRequest request);

    List<PatientProfileItemResponse> findPatientCode(FindPatientCodeRequest request);

    boolean sendOTP(SendOTPPatientProfileRequest request);
}
