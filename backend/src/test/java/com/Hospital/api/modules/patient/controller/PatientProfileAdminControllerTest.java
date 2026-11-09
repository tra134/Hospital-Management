package com.Hospital.api.modules.patient.controller;

import com.Hospital.api.common.exception.GlobalExceptionHandler;
import com.Hospital.api.common.exception.NotFoundException;
import com.Hospital.api.modules.examination.service.IMedicalExamServices;
import com.Hospital.api.modules.patient.service.IPatientProfileServices;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class PatientProfileAdminControllerTest {

    private MockMvc mockMvc;

    @Mock
    private IPatientProfileServices patientProfileServices;

    @Mock
    private IMedicalExamServices medicalExamServices;

    @InjectMocks
    private PatientProfileAdminController controller;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("GET /api/admin/patient-profiles/{id}/medical-records - should return 200")
    void getMedicalRecords_success() throws Exception {
        UUID id = UUID.randomUUID();
        when(medicalExamServices.getMedicalRecordsByPatientProfile(id)).thenReturn(List.of());

        mockMvc.perform(get("/api/admin/patient-profiles/{id}/medical-records", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.message", is("Get medical records successfully")))
                .andExpect(jsonPath("$.data", hasSize(0)));

        verify(medicalExamServices).getMedicalRecordsByPatientProfile(id);
    }

    @Test
    @DisplayName("GET /api/admin/patient-profiles/{id}/medical-records - unknown profile should return 404")
    void getMedicalRecords_notFound() throws Exception {
        UUID id = UUID.randomUUID();
        when(medicalExamServices.getMedicalRecordsByPatientProfile(id))
                .thenThrow(new NotFoundException("Patient Profile not found"));

        mockMvc.perform(get("/api/admin/patient-profiles/{id}/medical-records", id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.message", containsString("Patient Profile not found")));
    }
}
