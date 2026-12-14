package com.Hospital.api.modules.staff.repository;

import com.Hospital.api.modules.staff.entity.Cashier;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface CashierRepository extends JpaRepository<Cashier, UUID> {

    List<Cashier> findByDeletedIsFalse();
}
