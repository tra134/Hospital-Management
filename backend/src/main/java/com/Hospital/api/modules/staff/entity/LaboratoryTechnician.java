package com.Hospital.api.modules.staff.entity;

import com.Hospital.api.modules.examination.entity.MedicalTest;
import com.Hospital.api.modules.staff.entity.Staff;
import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.OneToMany;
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
@DiscriminatorValue("LaboratoryTechnician")
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
public class LaboratoryTechnician extends Staff {

    @OneToMany(mappedBy = "laboratoryTechnician")
    @JsonBackReference
    private List<MedicalTest> medicalTests = new ArrayList<>();
}