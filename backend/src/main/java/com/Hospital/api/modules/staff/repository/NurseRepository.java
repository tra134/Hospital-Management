package com.Hospital.api.modules.staff.repository;

import com.Hospital.api.modules.staff.constant.NurseType;
import com.Hospital.api.modules.organization.entity.Department;
import com.Hospital.api.modules.staff.entity.Nurse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface NurseRepository extends JpaRepository<Nurse, UUID> {

    Optional<Nurse> findByStaffIdAndDepartment(UUID staffId,
                                               Department department);

    Page<Nurse> findByFullNameContainingAndDepartmentAndNurseTypeAndDeletedIsFalse(
            String fullName,
            Department department,
            NurseType nurseType,
            Pageable pageable
    );

    List<Nurse> findByDepartmentIsNullAndNurseTypeIsNotNullAndDeletedIsFalse();

    long countByDepartmentAndDeletedIsFalse(Department department);

    Optional<Nurse> findByDepartmentAndHeadOfDepartmentIsTrue(Department department);

    List<Nurse> findByDepartment_DepartmentIdAndHeadOfDepartmentIsTrueAndDeletedIsFalse(int departmentId);
}
