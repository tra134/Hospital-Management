package com.Hospital.api.modules.inpatient.repository;

import com.Hospital.api.modules.inpatient.entity.Discharge;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface DischargeRepository extends JpaRepository<Discharge, UUID> {
}
