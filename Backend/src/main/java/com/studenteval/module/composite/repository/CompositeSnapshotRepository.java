package com.studenteval.module.composite.repository;

import com.studenteval.module.composite.entity.CompositeSnapshot;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface CompositeSnapshotRepository extends JpaRepository<CompositeSnapshot, Long> {
    List<CompositeSnapshot> findByAcademicYearAndScopeTypeAndStudentIdInAndDeletedAtIsNull(
            String academicYear,
            String scopeType,
            Collection<Long> studentIds
    );

    @Query("""
            SELECT s FROM CompositeSnapshot s
            WHERE s.deletedAt IS NULL
              AND (:academicYear IS NULL OR s.academicYear = :academicYear)
              AND (:scopeType IS NULL OR s.scopeType = :scopeType)
              AND (:className IS NULL OR s.className = :className)
            ORDER BY s.rankNo ASC, s.totalScore DESC, s.id ASC
            """)
    Page<CompositeSnapshot> searchAll(
            @Param("academicYear") String academicYear,
            @Param("scopeType") String scopeType,
            @Param("className") String className,
            Pageable pageable
    );

    @Query("""
            SELECT s FROM CompositeSnapshot s
            WHERE s.deletedAt IS NULL
              AND s.studentId IN :studentIds
              AND (:academicYear IS NULL OR s.academicYear = :academicYear)
              AND (:scopeType IS NULL OR s.scopeType = :scopeType)
              AND (:className IS NULL OR s.className = :className)
            ORDER BY s.rankNo ASC, s.totalScore DESC, s.id ASC
            """)
    Page<CompositeSnapshot> searchInStudents(
            @Param("studentIds") Collection<Long> studentIds,
            @Param("academicYear") String academicYear,
            @Param("scopeType") String scopeType,
            @Param("className") String className,
            Pageable pageable
    );
}
