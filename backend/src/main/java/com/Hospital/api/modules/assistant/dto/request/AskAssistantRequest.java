package com.Hospital.api.modules.assistant.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record AskAssistantRequest(
        @NotBlank @Size(max = 1000) String question,
        UUID medicalExaminationId,
        @Valid @Size(max = 6) List<HistoryMessage> history
) {
    public record HistoryMessage(
            @Pattern(regexp = "user|assistant") String role,
            @NotBlank @Size(max = 2000) String content
    ) {
    }
}
