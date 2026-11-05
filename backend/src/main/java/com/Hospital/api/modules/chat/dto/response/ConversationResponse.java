package com.Hospital.api.modules.chat.dto.response;

import com.Hospital.api.modules.chat.entity.Conversation;
import com.Hospital.api.modules.chat.entity.Message;
import lombok.Builder;

import java.time.Instant;
import java.util.UUID;

@Builder
public record ConversationResponse(
        UUID conversationId,
        UUID userId,
        String userName,
        String avatar,
        boolean lastMessageIsMine,
        String lastMessage,
        Instant lastMessageDate
) {
    public static ConversationResponse from(Conversation conversation,
                                            Message lastMessage,
                                            UUID currentUserId) {
        return ConversationResponse.builder()
                .conversationId(conversation.getConversationId())
                .userId(conversation.getAccount().getUserId())
                .userName(conversation.getAccount().getFullName())
                .avatar(conversation.getAccount().getAvatar())
                .lastMessageIsMine(lastMessage != null && currentUserId.equals(resolveSenderId(lastMessage)))
                .lastMessage(lastMessage != null ? lastMessage.getMessage() : null)
                .lastMessageDate(lastMessage != null ? lastMessage.getCreatedAt() : null)
                .build();
    }

    private static UUID resolveSenderId(Message message) {
        // Adjust based on how Message actually tracks its sender —
        // e.g. message.isSupportAgent() ? supportAgent.getStaffId() : conversation.getAccount().getUserId()
        return null;
    }
}