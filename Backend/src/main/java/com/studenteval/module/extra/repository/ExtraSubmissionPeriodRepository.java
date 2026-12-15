package com.studenteval.module.extra.repository;

import com.studenteval.common.enums.EducationLevel;
import com.studenteval.module.extra.entity.ExtraSubmissionPeriod;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ExtraSubmissionPeriodRepository extends JpaRepository<ExtraSubmissionPeriod, Long> {
    Optional<ExtraSubmissionPeriod> findByIdAndDeletedAtIsNull(Long id);

    @Query("""
            SELECT p FROM ExtraSubmissionPeriod p
            WHERE p.deletedAt IS NULL
              AND (:academicYear IS NULL OR p.academicYear = :academicYear)
              AND (:educationLevel IS NULL OR p.educationLevel = :educationLevel)
              AND (:teacherId IS NULL OR p.teacherId = :teacherId)
            """)
    Page<ExtraSubmissionPeriod> search(
            @Param("academicYear") String academicYear,
            @Param("educationLevel") EducationLevel educationLevel,
            @Param("teacherId") Long teacherId,
            Pageable pageable
    );
}
