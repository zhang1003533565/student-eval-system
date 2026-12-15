package com.studenteval.module.extra.repository;

import com.studenteval.common.enums.EducationLevel;
import com.studenteval.module.extra.entity.ExtraTemplate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ExtraTemplateRepository extends JpaRepository<ExtraTemplate, Long> {
    Optional<ExtraTemplate> findByIdAndDeletedAtIsNull(Long id);
    List<ExtraTemplate> findByIdInAndDeletedAtIsNull(Collection<Long> ids);

    @Query("""
            SELECT t FROM ExtraTemplate t
            WHERE t.deletedAt IS NULL
              AND (:educationLevel IS NULL OR t.educationLevel = :educationLevel)
              AND (:scoreType IS NULL OR t.scoreType = :scoreType)
            """)
    Page<ExtraTemplate> search(
            @Param("educationLevel") EducationLevel educationLevel,
            @Param("scoreType") String scoreType,
            Pageable pageable
    );
}
