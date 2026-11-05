package com.Hospital.api.modules.chat.dto.request;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record AcceptConversationRequest(
        @NotNull(message = "Conversation ID is required")
        UUID conversationId
) {
}