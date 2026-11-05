package com.Hospital.api.modules.staff.entity;

import com.Hospital.api.modules.pharmacy.entity.Prescription;
import com.Hospital.api.modules.staff.entity.Staff;
import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.OneToMany;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Entity
@DiscriminatorValue("Pharmacist")
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
public class Pharmacist extends Staff {

    @OneToMany(mappedBy = "pharmacist")
    @JsonBackReference
    private List<Prescription> prescriptions = new ArrayList<>();
}