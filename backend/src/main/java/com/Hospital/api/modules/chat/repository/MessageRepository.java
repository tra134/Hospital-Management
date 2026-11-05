package com.Hospital.api.modules.chat.repository;

import com.Hospital.api.modules.chat.entity.Conversation;
import com.Hospital.api.modules.chat.entity.Message;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface MessageRepository extends JpaRepository<Message, UUID> {

    Page<Message> findMessagesByConversationAndSequenceNumberGreaterThanOrderBySequenceNumber(
            Conversation conversation,
            int sequenceNumber,
            Pageable pageable
    );

    Page<Message> findMessagesByConversationAndSequenceNumberLessThanEqualOrderBySequenceNumberDesc(
            Conversation conversation,
            int sequenceNumber,
            Pageable pageable
    );
}