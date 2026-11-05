package com.Hospital.api.modules.address.repository;

import com.Hospital.api.modules.address.entity.Province;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProvinceRepository extends JpaRepository<Province, Integer> {
    List<Province> findProvincesByDeletedIsFalseOrderByProvinceNameAsc();
}
