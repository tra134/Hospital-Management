package com.Hospital.api.modules.organization.repository;

import com.Hospital.api.modules.organization.constant.ServiceType;
import com.Hospital.api.modules.organization.entity.Department;
import com.Hospital.api.modules.organization.entity.MedicalService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MedicalServiceRepository extends JpaRepository<MedicalService, Integer> {

    List<MedicalService> getByServiceTypeAndDeletedIsFalse(ServiceType serviceType);

    @Query("SELECT ms FROM MedicalService ms " +
            "WHERE ms.serviceName LIKE %:serviceName% " +
            "AND (ms.serviceType IN :serviceTypes OR ms.department IN :departments)")
    Page<MedicalService> findByServiceNameAndServiceTypeOrDepartment(
            @Param("serviceName") String serviceName,
            @Param("serviceTypes") List<ServiceType> serviceTypes,
            @Param("departments") List<Department> departments,
            Pageable pageable
    );

    List<MedicalService> findByServiceTypeAndDeletedIsFalseOrderByServiceName(ServiceType serviceType);

    Page<MedicalService> findByServiceTypeAndDeletedIsFalse(ServiceType serviceType, Pageable pageable);

    List<MedicalService> findByDepartmentAndServiceType(Department department,
                                                        ServiceType serviceType);
}