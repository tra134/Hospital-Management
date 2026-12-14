package com.Hospital.api.modules.inpatient.controller;

import com.Hospital.api.common.dto.PaginationResponse;
import com.Hospital.api.common.exception.GlobalExceptionHandler;
import com.Hospital.api.modules.inpatient.constant.DepartmentTransferState;
import com.Hospital.api.modules.inpatient.dto.request.AcceptDepartmentTransferRequest;
import com.Hospital.api.modules.inpatient.dto.request.CreateDepartmentTransferRequest;
import com.Hospital.api.modules.inpatient.service.IDepartmentTransferServices;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class DepartmentTransferControllerTest {

    @Mock
    private IDepartmentTransferServices transferServices;

    @InjectMocks
    private DepartmentTransferController controller;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private String roles(String method, Class<?>... parameters) throws Exception {
        return DepartmentTransferController.class.getMethod(method, parameters)
                .getAnnotation(PreAuthorize.class).value();
    }

    @Test
    @DisplayName("Doctors ask for a transfer; only head doctors and head nurses answer it")
    void rolesPerEndpoint() throws Exception {
        assertThat(roles("requestTransfer", String.class, CreateDepartmentTransferRequest.class))
                .isEqualTo("hasAnyRole('DOCTOR', 'HEAD_DOCTOR')");
        assertThat(roles("acceptTransfer", String.class, UUID.class, AcceptDepartmentTransferRequest.class))
                .isEqualTo("hasAnyRole('HEAD_DOCTOR', 'HEAD_NURSE')");
        assertThat(roles("rejectTransfer", String.class, UUID.class,
                com.Hospital.api.modules.inpatient.dto.request.RejectDepartmentTransferRequest.class))
                .isEqualTo("hasAnyRole('HEAD_DOCTOR', 'HEAD_NURSE')");
        assertThat(roles("getTransferHistory", String.class, UUID.class))
                .contains("NURSE", "HEAD_NURSE", "DOCTOR", "HEAD_DOCTOR");
    }

    @Test
    @DisplayName("POST /api/department-transfers rejects a request without a reason")
    void create_validatesBody() throws Exception {
        mockMvc.perform(post("/api/department-transfers")
                        .header("Authorization", "Bearer t")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"hospitalAdmissionId\":\"" + UUID.randomUUID() + "\",\"toDepartmentId\":2,\"reason\":\" \"}"))
                .andExpect(status().isBadRequest());
        verify(transferServices, never()).requestTransfer(any(), any());
    }

    @Test
    @DisplayName("POST /api/department-transfers passes a valid request to the service")
    void create_ok() throws Exception {
        UUID admissionId = UUID.randomUUID();

        mockMvc.perform(post("/api/department-transfers")
                        .header("Authorization", "Bearer t")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"hospitalAdmissionId\":\"" + admissionId + "\",\"toDepartmentId\":2,\"reason\":\"Tim\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
        verify(transferServices).requestTransfer("Bearer t", new CreateDepartmentTransferRequest(admissionId, 2, "Tim"));
    }

    @Test
    @DisplayName("PUT accept needs a room")
    void accept_needsRoom() throws Exception {
        mockMvc.perform(put("/api/department-transfers/{id}/accept", UUID.randomUUID())
                        .header("Authorization", "Bearer t")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("GET incoming passes the state filter and 1-based paging")
    void incoming() throws Exception {
        when(transferServices.getIncomingTransfers("Bearer t", DepartmentTransferState.REQUESTED, 2, 5))
                .thenReturn(PaginationResponse.<com.Hospital.api.modules.inpatient.dto.response.DepartmentTransferResponse>builder()
                        .page(2).limit(5).totalItems(0).totalPages(0).items(List.of()).build());

        mockMvc.perform(get("/api/department-transfers/incoming")
                        .header("Authorization", "Bearer t")
                        .param("state", "REQUESTED").param("page", "2").param("limit", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.page").value(2));
        verify(transferServices).getIncomingTransfers(eq("Bearer t"), eq(DepartmentTransferState.REQUESTED), eq(2), eq(5));
    }
}
