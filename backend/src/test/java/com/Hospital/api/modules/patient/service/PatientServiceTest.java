package com.Hospital.api.modules.patient.service;

import com.Hospital.api.modules.patient.dto.response.FilteredPatientsResponse;
import com.Hospital.api.modules.patient.entity.Patient;
import com.Hospital.api.modules.patient.repository.PatientProfileRepository;
import com.Hospital.api.modules.patient.repository.PatientRepository;
import com.Hospital.api.modules.patient.service.impl.PatientServicesImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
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
        when(patientRepository.findAll(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(patient("An"), patient("Binh")), PageRequest.of(0, 5), 2));

        FilteredPatientsResponse result = patientServices.getPaginationFilteredPatients("  ", 0, 5);

        assertThat(result.total()).isEqualTo(2);
        assertThat(result.patients()).hasSize(2);
        verify(patientRepository, never()).search(any(), any(), any());
    }

    @Test
    @DisplayName("Search text is normalized for the name and matched exactly for the other fields")
    void searchUsesNormalizedNameAndExactFields() {
        when(patientRepository.search(eq("%nguyen van an%"), eq("Nguyễn Văn An"), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(patient("Nguyễn Văn An")), PageRequest.of(0, 5), 1));

        FilteredPatientsResponse result = patientServices.getPaginationFilteredPatients(" Nguyễn Văn An ", 0, 5);

        assertThat(result.total()).isEqualTo(1);
        assertThat(result.patients().get(0).fullName()).isEqualTo("Nguyễn Văn An");
        verify(patientRepository, never()).findAll(any(Pageable.class));
    }

    @Test
    @DisplayName("The page is cut by the database and the total comes from the page")
    void paginationIsDoneByTheDatabase() {
        when(patientRepository.findAll(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(patient("Patient 6"), patient("Patient 7")),
                        PageRequest.of(1, 5), 7));

        FilteredPatientsResponse secondPage = patientServices.getPaginationFilteredPatients("", 1, 5);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(patientRepository).findAll(captor.capture());
        assertThat(captor.getValue().getPageNumber()).isEqualTo(1);
        assertThat(captor.getValue().getPageSize()).isEqualTo(5);
        assertThat(secondPage.total()).isEqualTo(7);
        assertThat(secondPage.page()).isEqualTo(1);
        assertThat(secondPage.patients()).hasSize(2);
    }

    @Test
    @DisplayName("A negative page and a zero limit are clamped")
    void clampsPageAndLimit() {
        when(patientRepository.findAll(any(Pageable.class))).thenReturn(Page.empty());

        FilteredPatientsResponse result = patientServices.getPaginationFilteredPatients(null, -3, 0);

        assertThat(result.page()).isZero();
        assertThat(result.limit()).isEqualTo(1);
        assertThat(result.patients()).isEmpty();
    }
}
