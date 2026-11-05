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

    Page<Staff> findPaginationByOrderByDeleted(Pageable pageable);

    @Query(value = "SELECT s FROM Staff s " +
            "WHERE s.deleted IN :deleted " +
            "AND TYPE(s) IN :classes " +
            "AND s.fullName LIKE %:fullName%"
    )
    Page<Staff> findStaffPage(
            @Param("fullName") String fullName,
            @Param("deleted") List<Boolean> deleted,
            @Param("classes") List<Class<? extends Staff>> classes,
            Pageable pageable
    );

    // Note: identical query to findStaffPage except return type — confirm both are
    // actually needed by distinct callers before keeping both long-term.
    @Query(value = "SELECT s FROM Staff s " +
            "WHERE s.deleted IN :deleted " +
            "AND TYPE(s) IN :classes " +
            "AND s.fullName LIKE %:fullName%"
    )
    List<Staff> findStaffList(
            @Param("fullName") String fullName,
            @Param("deleted") List<Boolean> deleted,
            @Param("classes") List<Class<? extends Staff>> classes
    );

    // TODO: rewrite for Postgres — FREETEXT is SQL Server-only and will fail on Supabase.
    // Straightforward candidate for to_tsvector/to_tsquery, no ranking/join complexity here.
    List<Staff> findFullTextSearchByFullNameAndDeletedIn(String fullName, List<Boolean> deleted);
}