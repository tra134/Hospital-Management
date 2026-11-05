package com.Hospital.api.modules.examination.dto.request;

import jakarta.validation.constraints.NotBlank;
import org.springframework.web.multipart.MultipartFile;

public record CompleteMedicalTestRequest(
        MultipartFile file,

        @NotBlank(message = "Test result is required")
        String testResult
) {
}