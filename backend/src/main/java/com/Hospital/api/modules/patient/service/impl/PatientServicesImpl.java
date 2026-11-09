package com.Hospital.api.modules.patient.service.impl;

import com.Hospital.api.modules.patient.entity.Patient;
import com.Hospital.api.modules.patient.entity.PatientProfile;
import com.Hospital.api.modules.patient.dto.response.FilteredPatientsResponse;
import com.Hospital.api.modules.patient.dto.response.PatientResponse;
import com.Hospital.api.common.exception.NotFoundException;
import com.Hospital.api.modules.patient.repository.PatientProfileRepository;
import com.Hospital.api.modules.patient.repository.PatientRepository;
import com.Hospital.api.modules.patient.service.IPatientServices;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class PatientServicesImpl implements IPatientServices {

    private final PatientRepository patientRepository;
    private final PatientProfileRepository patientProfileRepository;

    public PatientServicesImpl(
            PatientRepository patientRepository,
            PatientProfileRepository patientProfileRepository
    ) {
        this.patientRepository = patientRepository;
        this.patientProfileRepository = patientProfileRepository;
    }

    @Override
    public Patient createPatient(String identityNumber,
                                 PatientProfile patientProfile) {
        if (identityNumber != null && !identityNumber.isEmpty()) {
            Optional<Patient> optional = patientRepository.findByIdentityNumberAndDeletedIsFalse(identityNumber);
            if (optional.isPresent()) {
                return optional.get();
            }
        }

        Patient patient = new Patient();
        patient.setIdentityNumber(identityNumber);

        List<PatientProfile> patientProfiles = new ArrayList<>();
        patientProfiles.add(patientProfile);
        patient.setPatientProfiles(patientProfiles);

        patient.setDateOfBirth(patientProfile.getDateOfBirth());
        patient.setFullName(patientProfile.getFullName());
        patient.setPhoneNumber(patientProfile.getPhoneNumber());
        patient.setGender(patientProfile.getGender());
        patient.setDeleted(false);
        patientRepository.save(patient);

        patientProfile.setIdentityNumber(identityNumber);
        patientProfile.setPatient(patient);
        patientProfileRepository.save(patientProfile);

        return patient;
    }

    @Override
    public Patient findPatientByIdentityNumber(String identityNumber) {
        return patientRepository.findByIdentityNumberAndDeletedIsFalse(identityNumber).orElse(null);
    }

    @Override
    public FilteredPatientsResponse getPaginationFilteredPatients(String search,
                                                                  int page,
                                                                  int limit) {
        List<Patient> patients = (search == null || search.isBlank())
                ? patientRepository.findAll()
                : patientRepository.searchByFullNameOrPhoneNumberOrIdentityNumber(
                search, search, search);

        int safePage = Math.max(page, 0);
        int safeLimit = Math.max(limit, 1);
        Pageable pageable = PageRequest.of(safePage, safeLimit);
        int start = (int) pageable.getOffset();
        int end = Math.min((start + pageable.getPageSize()), patients.size());
        List<Patient> pageContent = (start <= end && start < patients.size())
                ? patients.subList(start, end)
                : List.of();

        List<PatientResponse> response = pageContent.stream()
                .map(PatientResponse::from)
                .toList();

        return new FilteredPatientsResponse(response, patients.size(), safePage, safeLimit);
    }

    @Override
    public PatientResponse getPatientById(UUID patientId) {
        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() -> new NotFoundException("Patient not found"));

        return PatientResponse.from(patient);
    }

    @Override
    public Patient findPatientByPatientCode(String patientCode) {
        return patientRepository.findPatientByPatientCodeAndDeletedIsFalse(patientCode)
                .orElseThrow(() -> new NotFoundException("Can't find Patient"));
    }
}