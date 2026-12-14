package com.Hospital.api.modules.pharmacy.repository;

import com.Hospital.api.modules.pharmacy.entity.Medicine;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public interface MedicineRepository extends JpaRepository<Medicine, Integer> {
    // Row lock so two dispenses cannot both read the same stock. Needs a transaction.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT m FROM Medicine m WHERE m.medicineId = :medicineId")
    Optional<Medicine> findByIdForUpdate(@Param("medicineId") int medicineId);

    Page<Medicine> findByMedicineNameContainingIgnoreCase(String medicineName, Pageable pageable);

    Page<Medicine> findByMedicineNameContainingIgnoreCaseAndDeletedIsFalse(
            String medicineName,
            Pageable pageable
    );
}
