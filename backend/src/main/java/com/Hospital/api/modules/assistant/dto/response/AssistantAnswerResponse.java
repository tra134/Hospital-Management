package com.Hospital.api.modules.assistant.dto.response;

import java.util.List;

public record AssistantAnswerResponse(String answer, List<String> sources) {
}
