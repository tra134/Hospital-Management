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

import java.util.Date;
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
    private Date otpCreatedAt;

    @JsonIgnore
    private Date otpExpiredAt;

    private boolean deleted;

    private Date createdAt;
    private Date updatedAt;

    @PrePersist
    public void prePersist() {
        this.temporaryUserId = UUID.randomUUID();
        this.createdAt = new Date();
        this.updatedAt = new Date();
    }

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = new Date();
    }
}