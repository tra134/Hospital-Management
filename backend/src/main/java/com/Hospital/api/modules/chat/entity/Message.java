package com.Hospital.api.modules.chat.entity;

import com.Hospital.api.modules.chat.entity.Conversation;
import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.Nationalized;

import java.util.Date;
import java.util.UUID;

@Entity
@Table(name = "message")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString(onlyExplicitlyIncluded = true)
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Message {

    @Id
    @EqualsAndHashCode.Include
    @ToString.Include
    private UUID messageId;

    @Nationalized
    private String message;

    @ToString.Include
    private int sequenceNumber;

    private boolean isSupportAgent;

    private Date createdAt;
    private Date lastModifiedAt;


    // --- Relationship ---
    @ManyToOne(fetch = FetchType.LAZY)
    @JsonBackReference
    private Conversation conversation;

    @PrePersist
    private void onCreate() {
        this.messageId = UUID.randomUUID();
        this.createdAt = new Date();
        this.lastModifiedAt = new Date();
    }

    @PreUpdate
    private void onUpdate() {
        this.lastModifiedAt = new Date();
    }
}