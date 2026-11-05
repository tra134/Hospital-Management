package com.Hospital.api.modules.organization.repository;

import com.Hospital.api.modules.organization.entity.Department;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DepartmentRepository extends JpaRepository<Department, Integer> {
    List<Department> findAllByDeletedIsFalseOrderByDepartmentNameAsc();

    List<Department> findAllByOrderByDepartmentNameDesc();

    Page<Department> findPaginationByOrderByDeleted(Pageable pageable);

    List<Department> findDepartmentByMedicalServicesEmpty();

    List<Department> findByDepartmentNameContaining(String departmentName);

    long countByDeletedFalse();
}