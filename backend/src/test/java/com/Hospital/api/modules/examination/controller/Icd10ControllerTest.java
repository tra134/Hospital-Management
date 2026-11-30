package com.Hospital.api.modules.examination.controller;

import com.Hospital.api.common.exception.GlobalExceptionHandler;
import com.Hospital.api.modules.examination.dto.response.Icd10Response;
import com.Hospital.api.modules.examination.service.IIcd10Services;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.hamcrest.Matchers.is;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class Icd10ControllerTest {

    private MockMvc mockMvc;

    @Mock
    private IIcd10Services icd10Services;

    @InjectMocks
    private Icd10Controller icd10Controller;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(icd10Controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void search_returnsCodes() throws Exception {
        when(icd10Services.search("viem", 10)).thenReturn(List.of(
                new Icd10Response("J18.9", "Viêm phổi, không xác định", "Bệnh hệ hô hấp")));

        mockMvc.perform(get("/api/icd10").param("q", "viem"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data[0].code", is("J18.9")))
                .andExpect(jsonPath("$.data[0].group", is("Bệnh hệ hô hấp")));

        verify(icd10Services).search("viem", 10);
    }
}
