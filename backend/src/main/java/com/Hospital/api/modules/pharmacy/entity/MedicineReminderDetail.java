package com.Hospital.api.modules.pharmacy.entity;

import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.pharmacy.entity.MedicineReminder;
import com.fasterxml.jackson.annotation.JsonBackReference;
import com.Hospital.api.modules.pharmacy.constant.MedicineUnit;
import jakarta.persistence.*;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.Nationalized;

import java.util.Date;
import java.util.UUID;

@Entity
@Table(name = "medicine_reminder_detail")
@Getter
@Setter
@NoArgsConstructor
@ToString(onlyExplicitlyIncluded = true)
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class MedicineReminderDetail {

    @Id
    @EqualsAndHashCode.Include
    @ToString.Include
    private UUID medicineReminderDetailId;

    private UUID confirmationId;

    private Date reminderTime;
    private Integer reminderIndex;

    @Nationalized
    @ToString.Include
    private String medicineName;

    private MedicineUnit medicineUnit;

    @Nationalized
    private String fullName;

    private float amount;

    private boolean used;
    private boolean ignore;
    private boolean received;

    private Date createdAt;
    private Date updatedAt;

    private boolean deleted;

    // --- Relationships ---
    @ManyToOne(fetch = FetchType.LAZY)
    @JsonBackReference
    private MedicineReminder medicineReminder;

    @ManyToOne(fetch = FetchType.LAZY)
    @JsonBackReference
    private Account account;

    @PrePersist
    public void prePersist() {
        this.medicineReminderDetailId = UUID.randomUUID();
        this.confirmationId = UUID.randomUUID();
        this.ignore = false;
        this.createdAt = new Date();
        this.updatedAt = new Date();
        this.deleted = false;
        this.received = false;
    }

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = new Date();
    }
}