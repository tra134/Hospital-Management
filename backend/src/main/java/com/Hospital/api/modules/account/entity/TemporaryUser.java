package com.Hospital.api.modules.account.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "temporary_user")
@Getter
@Setter
@NoArgsConstructor
@ToString(onlyExplicitlyIncluded = true)
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class TemporaryUser {

    @Id
    @EqualsAndHashCode.Include
    @ToString.Include
    private UUID temporaryUserId;

    @ToString.Include
    private String phoneNumber;

    @JsonIgnore
    private String otp;

    @JsonIgnore
    private int otpCount;

    @JsonIgnore
    private Instant otpCreatedAt;

    @JsonIgnore
    private Instant otpExpiredAt;

    private boolean deleted;

    private Instant createdAt;
    private Instant updatedAt;

    @PrePersist
    public void prePersist() {
        this.temporaryUserId = UUID.randomUUID();
        this.createdAt = Instant.now();
        this.updatedAt = Instant.now();
    }

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = Instant.now();
    }
}