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

    private static String imageBody(String mimeType, String data) {
        return "{\"question\":\"Hãy mô tả và giải thích ảnh này.\",\"image\":{\"mimeType\":\"" + mimeType
                + "\",\"data\":\"" + data + "\"}}";
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "application/pdf | aGVsbG8= | Định dạng ảnh không được hỗ trợ (chỉ nhận PNG, JPEG, WEBP, GIF)",
            "image/png | not*base64! | Dữ liệu ảnh không hợp lệ",
            "image/png | ' ' | Dữ liệu ảnh không hợp lệ"
    })
    @DisplayName("Invalid image is rejected with 400 before the service is called")
    void invalidImageIs400(String mimeType, String data, String message) throws Exception {
        mockMvc.perform(post("/api/assistant/ask").header("Authorization", "Bearer t")
                        .contentType(MediaType.APPLICATION_JSON).content(imageBody(mimeType, data)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(message));

        verify(assistantServices, never()).ask(anyString(), any());
    }

    @Test
    @DisplayName("Image larger than 4 MB is rejected with 400")
    void tooBigImageIs400() throws Exception {
        String data = java.util.Base64.getEncoder().encodeToString(new byte[4 * 1024 * 1024 + 1]);

        mockMvc.perform(post("/api/assistant/ask").header("Authorization", "Bearer t")
                        .contentType(MediaType.APPLICATION_JSON).content(imageBody("image/jpeg", data)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Ảnh vượt quá 4 MB"));

        verify(assistantServices, never()).ask(anyString(), any());
    }

    @Test
    @DisplayName("Valid image is passed through to the service")
    void validImageIsPassedThrough() throws Exception {
        String data = java.util.Base64.getEncoder().encodeToString(new byte[4 * 1024 * 1024]);
        when(assistantServices.ask(anyString(), any())).thenReturn(
                new com.Hospital.api.modules.assistant.dto.response.AssistantAnswerResponse("ok", java.util.List.of()));

        mockMvc.perform(post("/api/assistant/ask").header("Authorization", "Bearer t")
                        .contentType(MediaType.APPLICATION_JSON).content(imageBody("image/webp", data)))
                .andExpect(status().isOk());

        org.mockito.ArgumentCaptor<com.Hospital.api.modules.assistant.dto.request.AskAssistantRequest> captor =
                org.mockito.ArgumentCaptor.forClass(com.Hospital.api.modules.assistant.dto.request.AskAssistantRequest.class);
        verify(assistantServices).ask(anyString(), captor.capture());
        org.junit.jupiter.api.Assertions.assertEquals("image/webp", captor.getValue().image().mimeType());
        org.junit.jupiter.api.Assertions.assertEquals(data, captor.getValue().image().data());
    }
}
