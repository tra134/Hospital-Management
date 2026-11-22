package com.Hospital.api.modules.assistant.controller;

import com.Hospital.api.common.dto.GeneralResponse;
import com.Hospital.api.modules.assistant.dto.request.AskAssistantRequest;
import com.Hospital.api.modules.assistant.service.IAssistantServices;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/assistant")
public class AssistantController {
    private final IAssistantServices assistantServices;

    public AssistantController(IAssistantServices assistantServices) {
        this.assistantServices = assistantServices;
    }

    @PostMapping("/ask")
    public ResponseEntity<?> ask(
            @RequestHeader("Authorization") String authorization,
            @RequestBody @Valid AskAssistantRequest request
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Trả lời thành công",
                assistantServices.ask(authorization, request)));
    }
}
