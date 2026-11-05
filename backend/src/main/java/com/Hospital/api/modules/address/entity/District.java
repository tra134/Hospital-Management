package com.Hospital.api.modules.address.entity;

import com.Hospital.api.modules.address.entity.Province;
import com.Hospital.api.modules.address.entity.Ward;
import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.Nationalized;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "district")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(value = {"hibernateLazyInitializer", "handler"})
@ToString(onlyExplicitlyIncluded = true)
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class District {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Include
    @ToString.Include
    private int districtId;

    @Nationalized
    @ToString.Include
    private String districtName;

    private boolean deleted = false;

    @ManyToOne(fetch = FetchType.LAZY)
    @JsonBackReference
    private Province province;

    @OneToMany(mappedBy = "district")
    @JsonBackReference
    private List<Ward> wards = new ArrayList<>();
}