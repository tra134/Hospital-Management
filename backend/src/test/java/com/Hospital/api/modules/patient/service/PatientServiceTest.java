package com.Hospital.api.modules.patient.service;

import com.Hospital.api.modules.patient.dto.response.FilteredPatientsResponse;
import com.Hospital.api.modules.patient.entity.Patient;
import com.Hospital.api.modules.patient.repository.PatientProfileRepository;
import com.Hospital.api.modules.patient.repository.PatientRepository;
import com.Hospital.api.modules.patient.service.impl.PatientServicesImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PatientServiceTest {

    @Mock
    private PatientRepository patientRepository;
    @Mock
    private PatientProfileRepository patientProfileRepository;

    @InjectMocks
    private PatientServicesImpl patientServices;

    private Patient patient(String name) {
        Patient patient = new Patient();
        patient.setPatientId(UUID.randomUUID());
        patient.setFullName(name);
        return patient;
    }

    @Test
    @DisplayName("Blank search lists every patient without running the search query")
    void blankSearchReturnsAll() {
        when(patientRepository.findAll()).thenReturn(List.of(patient("An"), patient("Binh")));

        FilteredPatientsResponse result = patientServices.getPaginationFilteredPatients("  ", 0, 5);

        assertThat(result.total()).isEqualTo(2);
        assertThat(result.patients()).hasSize(2);
        verify(patientRepository, never())
                .searchByFullNameOrPhoneNumberOrIdentityNumber("  ", "  ", "  ");
    }

    @Test
    @DisplayName("Search text is matched against name, phone number and identity number")
    void searchUsesAllThreeFields() {
        when(patientRepository.searchByFullNameOrPhoneNumberOrIdentityNumber("an", "an", "an"))
                .thenReturn(List.of(patient("Nguyen Van An")));

        FilteredPatientsResponse result = patientServices.getPaginationFilteredPatients("an", 0, 5);

        assertThat(result.total()).isEqualTo(1);
        assertThat(result.patients().get(0).fullName()).isEqualTo("Nguyen Van An");
        verify(patientRepository, never()).findAll();
    }

    @Test
    @DisplayName("Results are paged but the total counts every match")
    void pagination() {
        List<Patient> all = new ArrayList<>();
        for (int i = 1; i <= 7; i++) {
            all.add(patient("Patient " + i));
        }
        when(patientRepository.findAll()).thenReturn(all);

        FilteredPatientsResponse secondPage = patientServices.getPaginationFilteredPatients("", 1, 5);

        assertThat(secondPage.total()).isEqualTo(7);
        assertThat(secondPage.patients()).hasSize(2);
        assertThat(secondPage.patients().get(0).fullName()).isEqualTo("Patient 6");
    }

    @Test
    @DisplayName("A page past the end is empty")
    void pageBeyondEnd() {
        when(patientRepository.findAll()).thenReturn(List.of(patient("An")));

        FilteredPatientsResponse result = patientServices.getPaginationFilteredPatients(null, 3, 5);

        assertThat(result.total()).isEqualTo(1);
        assertThat(result.patients()).isEmpty();
    }
}
