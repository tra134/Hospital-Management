package com.Hospital.api.modules.staff.entity;

import com.Hospital.api.modules.organization.entity.Department;
import com.Hospital.api.modules.inpatient.entity.Discharge;
import com.Hospital.api.modules.schedule.entity.DoctorSchedule;
import com.Hospital.api.modules.inpatient.entity.HospitalAdmission;
import com.Hospital.api.modules.inpatient.entity.HospitalizationDetail;
import com.Hospital.api.modules.rating.entity.Rating;
import com.Hospital.api.modules.staff.entity.Staff;
import com.Hospital.api.modules.staff.constant.Degree;
import jakarta.persistence.*;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.util.ArrayList;
import java.util.List;

@Entity
@NoArgsConstructor
@Setter
@Getter
@DiscriminatorValue("Doctor")
@ToString(callSuper = true, onlyExplicitlyIncluded = true)
@EqualsAndHashCode(callSuper = true)
public class Doctor extends Staff {

    @ToString.Include
    private Degree degree;

    @ToString.Include
    private double rating = 0;

    private boolean headOfDepartment = false;

    // --- Relationships ---
    @ManyToOne(fetch = FetchType.LAZY)
    private Department department;

    @OneToMany(mappedBy = "doctor")
    private List<Rating> ratings = new ArrayList<>();

    @OneToMany(mappedBy = "doctor")
    private List<DoctorSchedule> doctorSchedules = new ArrayList<>();

    @OneToMany(mappedBy = "doctor")
    private List<HospitalAdmission> hospitalAdmissions = new ArrayList<>();

    @OneToMany(mappedBy = "treatingDoctor")
    private List<HospitalizationDetail> hospitalizationDetails = new ArrayList<>();

    @OneToMany(mappedBy = "doctor")
    private List<Discharge> discharges = new ArrayList<>();
}