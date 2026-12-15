package com.studenteval.module.org.repository;

import com.studenteval.module.org.entity.OrgGrade;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface OrgGradeRepository extends JpaRepository<OrgGrade, Long> {
    Optional<OrgGrade> findByIdAndDeletedAtIsNull(Long id);
    boolean existsByNameAndDeletedAtIsNull(String name);
    boolean existsByNameAndIdNotAndDeletedAtIsNull(String name, Long id);
    Page<OrgGrade> findByDeletedAtIsNull(Pageable pageable);
}
