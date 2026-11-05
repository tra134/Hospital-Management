package com.Hospital.api.repository;

import com.Hospital.api.entity.Prescription;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface PrescriptionRepository extends JpaRepository<Prescription, UUID> {
    // TODO: patient-side prescription lookups are added with the medicine reminder feature.
}
