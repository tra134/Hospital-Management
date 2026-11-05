package com.Hospital.api.entity;

import com.Hospital.api.entity.Staff;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@Entity
@DiscriminatorValue("Admin")
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
public class Admin extends Staff {
}