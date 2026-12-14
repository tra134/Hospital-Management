package com.Hospital.api.modules.inpatient.repository;

import com.Hospital.api.modules.inpatient.constant.DepartmentTransferState;
import com.Hospital.api.modules.inpatient.entity.DepartmentTransfer;
import com.Hospital.api.modules.inpatient.entity.HospitalAdmission;
import com.Hospital.api.modules.organization.entity.Department;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface DepartmentTransferRepository extends JpaRepository<DepartmentTransfer, UUID> {

    List<DepartmentTransfer> findByHospitalAdmissionOrderByRequestedAtAsc(HospitalAdmission hospitalAdmission);

    boolean existsByHospitalAdmissionAndState(HospitalAdmission hospitalAdmission, DepartmentTransferState state);

    Page<DepartmentTransfer> findByToDepartmentOrderByRequestedAtDesc(Department department, Pageable pageable);

    Page<DepartmentTransfer> findByToDepartmentAndStateOrderByRequestedAtDesc(
            Department department, DepartmentTransferState state, Pageable pageable);

    Page<DepartmentTransfer> findByFromDepartmentOrderByRequestedAtDesc(Department department, Pageable pageable);

    Page<DepartmentTransfer> findByFromDepartmentAndStateOrderByRequestedAtDesc(
            Department department, DepartmentTransferState state, Pageable pageable);
}
