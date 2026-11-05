package com.Hospital.api.modules.pharmacy.repository;

import com.Hospital.api.modules.pharmacy.entity.Medicine;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface MedicineRepository extends JpaRepository<Medicine, Integer> {
    Page<Medicine> findByMedicineNameContainingIgnoreCase(String medicineName, Pageable pageable);

    Page<Medicine> findByMedicineNameContainingIgnoreCaseAndDeletedIsFalse(
            String medicineName,
            Pageable pageable
    );
}
