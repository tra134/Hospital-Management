package com.Hospital.api.modules.address.repository;

import com.Hospital.api.modules.address.entity.Nation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface NationRepository extends JpaRepository<Nation, Integer> {
}
