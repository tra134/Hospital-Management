package com.Hospital.api.modules.inpatient.entity;

import com.Hospital.api.modules.staff.entity.Doctor;
import com.Hospital.api.modules.inpatient.entity.HospitalAdmission;
import com.Hospital.api.modules.staff.entity.Nurse;
import com.Hospital.api.modules.pharmacy.entity.Prescription;
import com.Hospital.api.modules.payment.entity.Transaction;
import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.*;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.Nationalized;

import java.time.LocalDate;
import java.util.Date;
import java.util.UUID;

@Entity
@Table(name = "discharge")
@Getter
@Setter
@NoArgsConstructor
@ToString(onlyExplicitlyIncluded = true)
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Discharge {

    @Id
    @EqualsAndHashCode.Include
    @ToString.Include
    private UUID dischargeId;

    @Nationalized
    private String dischargeSummary;

    @Nationalized
    private String treatments;

    @Nationalized
    private String note;

    @ToString.Include
    private LocalDate dischargeDate;

    private LocalDate reExaminationDate;

    private Date createdAt;
    private Date lastModifiedAt;

    // --- Relationships ---
    @OneToOne(mappedBy = "discharge", fetch = FetchType.LAZY)
    @JsonBackReference
    private Prescription prescription;

    @OneToOne
    @JoinColumn(name = "hospitalAdmissionId", referencedColumnName = "hospitalAdmissionId")
    @JsonBackReference
    private HospitalAdmission hospitalAdmission;

    @ManyToOne(fetch = FetchType.LAZY)
    @JsonBackReference
    private Nurse nurse;

    @ManyToOne(fetch = FetchType.LAZY)
    @JsonBackReference
    private Doctor doctor;


    /*certain operations on the parent entity,
    automatically perform the same operation on the related child entity */
    @OneToOne(cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @JoinColumn(name = "transactionId", referencedColumnName = "transactionId")
    @JsonBackReference
    private Transaction transaction;

    @PrePersist
    public void prePersist() {
        this.dischargeId = UUID.randomUUID();
        this.createdAt = new Date();
        this.lastModifiedAt = new Date();
    }

    @PreUpdate
    public void preUpdate() {
        this.lastModifiedAt = new Date();
    }
}