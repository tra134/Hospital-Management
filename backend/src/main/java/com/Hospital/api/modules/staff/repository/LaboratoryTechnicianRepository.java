package com.Hospital.api.modules.staff.repository;

import com.Hospital.api.modules.staff.entity.LaboratoryTechnician;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface LaboratoryTechnicianRepository extends JpaRepository<LaboratoryTechnician, UUID> {

    List<LaboratoryTechnician> findByDeletedIsFalse();
}
