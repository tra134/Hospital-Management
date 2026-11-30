package com.Hospital.api.modules.examination.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.Nationalized;

@Entity
@Table(name = "icd10_code")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(value = {"hibernateLazyInitializer", "handler"})
@ToString(onlyExplicitlyIncluded = true)
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Icd10Code {

    @Id
    @Column(length = 10)
    @EqualsAndHashCode.Include
    @ToString.Include
    private String code;

    @Nationalized
    @Column(nullable = false)
    private String nameVi;

    @Nationalized
    private String groupName;

    @Column(nullable = false)
    private String nameSearch;
}
