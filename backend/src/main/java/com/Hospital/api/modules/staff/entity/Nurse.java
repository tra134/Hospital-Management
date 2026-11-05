package com.Hospital.api.modules.staff.entity;

import com.Hospital.api.modules.organization.entity.Department;
import com.Hospital.api.modules.inpatient.entity.Discharge;
import com.Hospital.api.modules.inpatient.entity.HospitalAdmission;
import com.Hospital.api.modules.inpatient.entity.HospitalizationDetail;
import com.Hospital.api.modules.schedule.entity.NurseSchedule;
import com.Hospital.api.modules.staff.entity.Staff;
import com.fasterxml.jackson.annotation.JsonBackReference;
import com.Hospital.api.modules.staff.constant.NurseType;
import jakarta.persistence.*;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Entity
@DiscriminatorValue("Nurse")
@ToString(callSuper = true, onlyExplicitlyIncluded = true)
@EqualsAndHashCode(callSuper = true)
public class Nurse extends Staff {

    private boolean headOfDepartment = false;

    @ToString.Include
    private NurseType nurseType;

    // --- Relationships ---
    @ManyToOne(fetch = FetchType.LAZY)
    @JsonBackReference
    private Department department;

    @OneToMany(mappedBy = "nurse")
    @JsonBackReference
    private List<HospitalAdmission> hospitalAdmissions = new ArrayList<>();

    @OneToMany(mappedBy = "nurse")
    @JsonBackReference
    private List<HospitalizationDetail> hospitalizationDetails = new ArrayList<>();

    @OneToMany(mappedBy = "nurse")
    @JsonBackReference
    private List<Discharge> discharges = new ArrayList<>();

    @OneToMany(mappedBy = "nurse")
    @JsonBackReference
    private List<NurseSchedule> nurseSchedules = new ArrayList<>();
}