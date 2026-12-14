package com.Hospital.api.modules.staff.entity;

import com.Hospital.api.common.util.SearchText;
import com.Hospital.api.modules.account.entity.Account;
import com.fasterxml.jackson.annotation.JsonBackReference;
import com.Hospital.api.common.constant.Gender;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.Nationalized;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "staff", indexes = {
        @Index(name = "idx_staff_full_name_search", columnList = "fullNameSearch")
})
@NoArgsConstructor
@AllArgsConstructor
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "dtype")
@ToString(onlyExplicitlyIncluded = true)
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Staff {

    @Id
    @EqualsAndHashCode.Include
    @ToString.Include
    protected UUID staffId;

    @Nationalized
    @ToString.Include
    protected String fullName;

    // Accent-free lowercase copy of fullName, kept in sync by the lifecycle callbacks.
    protected String fullNameSearch;

    protected String phoneNumber;
    protected String identityNumber;
    protected Gender gender;
    protected LocalDate dateOfBirth;

    protected Instant createdAt;
    protected Instant lastModifiedAt;

    protected String avatar;

    protected boolean deleted;

    protected String msGraphId;

    @OneToOne(mappedBy = "staff", fetch = FetchType.LAZY)
    @JsonBackReference
    private Account account;

    @PrePersist
    private void onCreate() {
        this.staffId = UUID.randomUUID();
        this.createdAt = Instant.now();
        this.lastModifiedAt = Instant.now();
        this.fullNameSearch = SearchText.normalize(this.fullName);
    }

    @PreUpdate
    private void onUpdate() {
        this.lastModifiedAt = Instant.now();
        this.fullNameSearch = SearchText.normalize(this.fullName);
    }
}