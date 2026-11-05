package com.Hospital.api.modules.address.repository;

import com.Hospital.api.modules.address.entity.District;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DistrictRepository extends JpaRepository<District, Integer> {
    List<District> findDistrictsByDeletedIsFalseAndProvince_ProvinceIdOrderByDistrictNameAsc(int provinceId);
}
