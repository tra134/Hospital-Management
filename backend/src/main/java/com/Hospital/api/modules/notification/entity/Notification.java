package com.Hospital.api.modules.notification.entity;

import com.Hospital.api.modules.account.entity.Account;
import com.fasterxml.jackson.annotation.JsonBackReference;
import com.Hospital.api.modules.notification.constant.NotificationState;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.Nationalized;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "notification")
@Getter
@Setter
@ToString(onlyExplicitlyIncluded = true)
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Notification {

    @Id
    @EqualsAndHashCode.Include
    @ToString.Include
    private UUID notificationId;

    @Nationalized
    @ToString.Include
    private String title;

    @Nationalized
    private String content;

    @Nationalized
    private String data;

    @ToString.Include
    private NotificationState state = NotificationState.NOT_RECEIVED;

    private Instant createdAt;
    private Instant lastModifiedAt;

    private boolean deleted;

    // --- Relationship ---
    @ManyToOne(fetch = FetchType.LAZY)
    @JsonBackReference
    private Account account;

    @PrePersist
    private void onCreate() {
        this.notificationId = UUID.randomUUID();
        this.createdAt = Instant.now();
        this.lastModifiedAt = Instant.now();
    }

    @PreUpdate
    private void onUpdate() {
        this.lastModifiedAt = Instant.now();
    }
}