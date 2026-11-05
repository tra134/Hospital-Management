package com.Hospital.api.modules.pharmacy.repository;

import com.Hospital.api.modules.pharmacy.entity.Prescription;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface PrescriptionRepository extends JpaRepository<Prescription, UUID> {
    // TODO: patient-side prescription lookups are added with the medicine reminder feature.
}
