package com.Hospital.api.modules.inpatient.controller;

import com.Hospital.api.common.dto.PaginationResponse;
import com.Hospital.api.common.exception.GlobalExceptionHandler;
import com.Hospital.api.modules.inpatient.constant.HospitalAdmissionState;
import com.Hospital.api.modules.inpatient.dto.response.DoctorHospitalAdmissionResponse;
import com.Hospital.api.modules.inpatient.service.IHospitalAdmissionServices;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class DoctorHospitalAdmissionControllerTest {

    @Mock
    private IHospitalAdmissionServices services;
    @InjectMocks
    private DoctorHospitalAdmissionController controller;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler()).build();
    }

    @Test
    @DisplayName("GET passes state and 1-based paging; only doctors and head doctors may call it")
    void list() throws Exception {
        when(services.getDoctorHospitalAdmissions("Bearer t", HospitalAdmissionState.BEING_TREATED, 2, 5))
                .thenReturn(PaginationResponse.<DoctorHospitalAdmissionResponse>builder()
                        .page(2).limit(5).totalItems(0).totalPages(0).items(List.of()).build());

        mockMvc.perform(get("/api/doctor/hospital-admissions")
                        .header("Authorization", "Bearer t")
                        .param("state", "BEING_TREATED").param("page", "2").param("limit", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.page").value(2));
        verify(services).getDoctorHospitalAdmissions("Bearer t", HospitalAdmissionState.BEING_TREATED, 2, 5);

        String roles = DoctorHospitalAdmissionController.class
                .getMethod("getHospitalAdmissions", String.class, HospitalAdmissionState.class, int.class, int.class)
                .getAnnotation(PreAuthorize.class).value();
        assertThat(roles).contains("DOCTOR").contains("HEAD_DOCTOR").doesNotContain("NURSE");
    }
}
