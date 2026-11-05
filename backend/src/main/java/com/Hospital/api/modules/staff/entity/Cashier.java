package com.Hospital.api.modules.staff.entity;

import com.Hospital.api.modules.staff.entity.Staff;
import com.Hospital.api.modules.payment.entity.Transaction;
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
@DiscriminatorValue("Cashier")
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
public class Cashier extends Staff {

    @OneToMany(mappedBy = "cashier")
    @JsonBackReference
    private List<Transaction> transactions = new ArrayList<>();
}