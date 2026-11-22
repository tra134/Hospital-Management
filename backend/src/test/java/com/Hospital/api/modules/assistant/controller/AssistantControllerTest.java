package com.Hospital.api.modules.assistant.controller;

import com.Hospital.api.common.exception.GlobalExceptionHandler;
import com.Hospital.api.common.exception.StatusCodeException;
import com.Hospital.api.modules.assistant.service.IAssistantServices;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AssistantControllerTest {
    private static final String BODY = "{\"question\":\"Giờ khám?\"}";

    private MockMvc mockMvc;
    @Mock
    private IAssistantServices assistantServices;
    @InjectMocks
    private AssistantController assistantController;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(assistantController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    // Every StatusCodeException thrown in main code keeps its own status and message:
    // the 2 assistant ones and the 13 in other modules (same message and status listed once).
    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "Trợ lý chưa được cấu hình | 503",
            "Không kết nối được dịch vụ trợ lý | 502",
            "Trợ lý đang quá tải, vui lòng thử lại sau | 503",
            "Department already has a medical examination service | 409",
            "Medical service not found | 404",
            "Internal server error | 500",
            "Can't create payment. Internal Server Error | 500",
            "Phone number not valid | 409",
            "Booking is cancelled | 400",
            "Room not valid | 410",
            "Patient is registered | 411",
            "Patient is not registered | 411"
    })
    @DisplayName("StatusCodeException keeps its status code and message")
    void statusCodeExceptionKeepsStatus(String message, int code) throws Exception {
        when(assistantServices.ask(anyString(), any())).thenThrow(new StatusCodeException(message, code));

        mockMvc.perform(post("/api/assistant/ask").header("Authorization", "Bearer t")
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().is(code))
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value(message))
                .andExpect(jsonPath("$.statusCode").value(code));
    }

    @Test
    @DisplayName("Blank question is rejected with 400 before the service is called")
    void blankQuestionIs400() throws Exception {
        mockMvc.perform(post("/api/assistant/ask").header("Authorization", "Bearer t")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"question\":\" \"}"))
                .andExpect(status().isBadRequest());

        verify(assistantServices, never()).ask(anyString(), any());
    }

    @Test
    @DisplayName("Unexpected exception still returns 500")
    void unexpectedExceptionIs500() throws Exception {
        when(assistantServices.ask(anyString(), any())).thenThrow(new IllegalStateException("boom"));

        mockMvc.perform(post("/api/assistant/ask").header("Authorization", "Bearer t")
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.statusCode").value(500));
    }
}
