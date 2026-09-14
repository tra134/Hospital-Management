package com.Hospital.api.dto.response.chat;

import com.Hospital.api.entity.Conversation;
import com.Hospital.api.entity.Message;
import lombok.Builder;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Builder
public record MessagesResponse(
        UUID conversationId,
        String conversationState,
        List<MessageResponse> messages
) {
    public record MessageResponse(
            UUID messageId,
            String message,
            int sequenceNumber,
            boolean isSupportAgent,
            Instant createdAt
    ) {
        public static MessageResponse from(Message message) {
            return new MessageResponse(
                    message.getMessageId(),
                    message.getMessage(),
                    message.getSequenceNumber(),
                    message.isSupportAgent(),
                    message.getCreatedAt() != null ? message.getCreatedAt().toInstant() : null
            );
        }
    }

    public static MessagesResponse from(Conversation conversation,
                                        List<Message> messages) {
        return MessagesResponse.builder()
                .conversationId(conversation.getConversationId())
                .conversationState(conversation.getState() != null ? conversation.getState().toString() : null)
                .messages(messages.stream().map(MessageResponse::from).toList())
                .build();
    }
}