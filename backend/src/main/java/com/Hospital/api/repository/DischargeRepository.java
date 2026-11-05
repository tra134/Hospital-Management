package com.Hospital.api.repository;

import com.Hospital.api.entity.Discharge;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface DischargeRepository extends JpaRepository<Discharge, UUID> {
}
