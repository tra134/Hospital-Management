package com.Hospital.api.modules.chat.repository;

import com.Hospital.api.modules.chat.constant.ConversationState;
import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.chat.entity.Conversation;
import com.Hospital.api.modules.staff.entity.SupportAgent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ConversationRepository extends JpaRepository<Conversation, UUID> {

    Optional<Conversation> findByAccountAndState(Account account,
                                                 ConversationState state);

    boolean existsByAccountAndState(Account account,
                                    ConversationState state);

    List<Conversation> findBySupportAgentAndState(SupportAgent supportAgent,
                                                  ConversationState state);

    List<Conversation> findByStateOrderByCreatedAt(ConversationState state);
}