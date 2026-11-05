package com.Hospital.api.modules.account.entity;

import com.Hospital.api.modules.account.entity.Account;
import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.Date;

@Entity
@Table(name = "device")
@Getter
@Setter
@ToString(onlyExplicitlyIncluded = true)
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Device {

    @Id
    @EqualsAndHashCode.Include
    @ToString.Include
    private String jwtTokenId;

    @ToString.Include
    private String deviceId;

    @ToString.Include
    private String deviceName;

    private String systemName;
    private String systemVersion;

    private String fcmToken;

    private boolean deleted;

    private Date lastAccessedAt;
    private Date firstAccessedAt;

    // --- Relationship ---
    @ManyToOne(fetch = FetchType.LAZY)
    @JsonBackReference
    private Account account;
}