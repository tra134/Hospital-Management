package com.Hospital.api.modules.account.entity;

import com.Hospital.api.modules.chat.entity.Conversation;
import com.Hospital.api.modules.account.entity.Device;
import com.Hospital.api.modules.notification.entity.Notification;
import com.Hospital.api.modules.patient.entity.PatientProfile;
import com.Hospital.api.modules.staff.entity.Staff;
import com.Hospital.api.modules.payment.entity.Transaction;
import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.Nationalized;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "account")
@Getter
@Setter
@NoArgsConstructor
@ToString(onlyExplicitlyIncluded = true)
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Account {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @EqualsAndHashCode.Include
    @ToString.Include
    private UUID userId;

    @Nationalized
    @ToString.Include
    private String fullName;

    @Email
    @ToString.Include
    private String email;

    @JsonIgnore
    private String password;

    private String phoneNumber;

    private String avatar;

    private Integer numberOfProfile;

    private boolean deleted;

    // --- OTP (sensitive — never serialized) ---
    @JsonIgnore
    private String otp;

    @JsonIgnore
    private int otpCount;

    @JsonIgnore
    private Date otpCreatedAt;

    @JsonIgnore
    private Date otpExpiredAt;

    private Date createdAt;

    private Date lastModifiedAt;

    // --- Wallet (sensitive) ---
    private BigDecimal balance;

    @JsonIgnore
    private String walletPin;

    private Boolean walletLocked;

    @JsonIgnore
    private Integer walletPinCount;

    private Date walletCreatedAt;

    // --- Relationships ---
    @OneToOne(cascade = CascadeType.ALL)
    @JoinColumn(name = "staffId", referencedColumnName = "staffId")
    @JsonBackReference
    private Staff staff;

    @OneToMany(mappedBy = "account")
    @JsonBackReference
    private List<PatientProfile> patientProfile = new ArrayList<>();

    @OneToMany(mappedBy = "account")
    @JsonBackReference
    private List<Device> devices = new ArrayList<>();

    @OneToMany(mappedBy = "account")
    @JsonBackReference
    private List<Notification> notifications = new ArrayList<>();

    @OneToMany(mappedBy = "account")
    @JsonBackReference
    private List<Transaction> transactions = new ArrayList<>();

    @OneToMany(mappedBy = "account")
    @JsonBackReference
    private List<Conversation> conversations = new ArrayList<>();

    @PrePersist
    private void onCreate() {
        this.createdAt = new Date();
        this.lastModifiedAt = new Date();
        this.numberOfProfile = 0;
        this.balance = null;
        this.walletLocked = true;
        this.walletPinCount = 0;
        this.walletCreatedAt = null;
    }

    @PreUpdate
    private void onUpdate() {
        this.lastModifiedAt = new Date();
    }
}