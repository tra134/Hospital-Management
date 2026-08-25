package com.Hospital.api.entity;

import com.Hospital.api.entity.DoctorSchedule;
import com.fasterxml.jackson.annotation.JsonBackReference;
import com.Hospital.api.constant.Degree;
import jakarta.annotation.Nullable;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.util.ArrayList;
import java.util.List;

@Entity
@NoArgsConstructor
@AllArgsConstructor
@Setter
@Getter
@DiscriminatorValue("Doctor")
@ToString(callSuper = true, onlyExplicitlyIncluded = true)
@EqualsAndHashCode(callSuper = true)
public class Doctor extends Staff {

    @Nullable
    @ToString.Include
    private Degree degree;

    @ToString.Include
    private double rating = 0;

    private boolean headOfDepartment = false;

    // --- Relationships ---
    @ManyToOne(fetch = FetchType.LAZY)
    @JsonBackReference
    private Department department;

    @OneToMany(mappedBy = "doctor")
    @JsonBackReference
    private List<Rating> ratings = new ArrayList<>();

    @OneToMany(mappedBy = "doctor")
    @JsonBackReference
    private List<DoctorSchedule> doctorSchedules = new ArrayList<>();

    @OneToMany(mappedBy = "doctor")
    @JsonBackReference
    private List<HospitalAdmission> hospitalAdmissions = new ArrayList<>();

    @OneToMany(mappedBy = "treatingDoctor")
    @JsonBackReference
    private List<HospitalizationDetail> hospitalizationDetails = new ArrayList<>();

    @OneToMany(mappedBy = "doctor")
    @JsonBackReference
    private List<Discharge> discharges = new ArrayList<>();
}