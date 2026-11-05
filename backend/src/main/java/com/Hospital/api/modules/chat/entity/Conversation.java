package com.Hospital.api.modules.chat.entity;

import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.staff.entity.SupportAgent;
import com.fasterxml.jackson.annotation.JsonBackReference;
import com.Hospital.api.modules.chat.constant.ConversationState;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "conversation")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString(onlyExplicitlyIncluded = true)
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Conversation {

    @Id
    @EqualsAndHashCode.Include
    @ToString.Include
    private UUID conversationId;

    @ToString.Include
    private ConversationState state;

    private int maxSequenceNumber;

    private Instant createdAt;
    private Instant lastModifiedAt;


    // --- Relationships ---
    @ManyToOne(fetch = FetchType.LAZY)
    @JsonBackReference
    private SupportAgent supportAgent;

    @ManyToOne(fetch = FetchType.LAZY)
    @JsonBackReference
    private Account account;

    @OneToMany(mappedBy = "conversation")
    @JsonBackReference
    private List<Message> messages = new ArrayList<>();

    @PrePersist
    private void onCreate() {
        this.conversationId = UUID.randomUUID();
        this.createdAt = Instant.now();
        this.lastModifiedAt = Instant.now();
        this.maxSequenceNumber = 0;
    }

    @PreUpdate
    private void onUpdate() {
        this.lastModifiedAt = Instant.now();
    }
}