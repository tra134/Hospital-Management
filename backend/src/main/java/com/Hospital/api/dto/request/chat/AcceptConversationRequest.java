package com.Hospital.api.dto.request.chat;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record AcceptConversationRequest(
        @NotNull(message = "Conversation ID is required")
        UUID conversationId
) {
}