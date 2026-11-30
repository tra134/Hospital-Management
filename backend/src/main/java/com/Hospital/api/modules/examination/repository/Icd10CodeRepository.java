package com.Hospital.api.modules.examination.repository;

import com.Hospital.api.modules.examination.entity.Icd10Code;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface Icd10CodeRepository extends JpaRepository<Icd10Code, String> {

    List<Icd10Code> findTop2ByNameSearch(String nameSearch);

    @Query("select c from Icd10Code c"
            + " where c.code like concat(:code, '%') escape '\\'"
            + " or c.nameSearch like concat('%', :name, '%') escape '\\'"
            + " order by case when c.nameSearch like concat(:name, '%') escape '\\' then 0 else 1 end,"
            + " length(c.code), c.code")
    List<Icd10Code> search(@Param("code") String codePrefix, @Param("name") String name, Pageable pageable);
}
