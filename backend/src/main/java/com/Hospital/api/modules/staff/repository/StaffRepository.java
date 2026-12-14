package com.Hospital.api.modules.staff.repository;

import com.Hospital.api.modules.staff.entity.Staff;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface StaffRepository extends JpaRepository<Staff, UUID> {

    @Query(value = "SELECT s FROM Staff s " +
            "WHERE s.deleted IN :deleted " +
            "AND TYPE(s) IN :classes " +
            "AND (:namePattern = '%%' OR s.fullNameSearch LIKE :namePattern " +
            "OR s.phoneNumber = :exact OR s.identityNumber = :exact)"
    )
    Page<Staff> findStaffPage(
            @Param("namePattern") String namePattern,
            @Param("exact") String exact,
            @Param("deleted") List<Boolean> deleted,
            @Param("classes") List<Class<? extends Staff>> classes,
            Pageable pageable
    );
}