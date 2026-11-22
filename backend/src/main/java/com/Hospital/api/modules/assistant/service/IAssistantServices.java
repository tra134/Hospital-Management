package com.Hospital.api.modules.assistant.service;

import com.Hospital.api.modules.assistant.dto.request.AskAssistantRequest;
import com.Hospital.api.modules.assistant.dto.response.AssistantAnswerResponse;

public interface IAssistantServices {
    AssistantAnswerResponse ask(String authorization, AskAssistantRequest request);
}
