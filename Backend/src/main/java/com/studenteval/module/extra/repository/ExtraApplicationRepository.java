package com.studenteval.module.extra.repository;

import com.studenteval.module.extra.entity.ExtraApplication;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ExtraApplicationRepository extends JpaRepository<ExtraApplication, Long> {
    boolean existsByStudentIdAndDeletedAtIsNull(Long studentId);
    boolean existsByTemplateIdAndDeletedAtIsNull(Long templateId);
    Optional<ExtraApplication> findByIdAndDeletedAtIsNull(Long id);

    @Query("""
            SELECT COUNT(a) > 0 FROM ExtraApplication a
            WHERE a.deletedAt IS NULL
              AND a.studentId = :studentId
              AND a.achievementCode = :achievementCode
              AND a.status NOT IN ('WITHDRAWN', 'REJECTED')
              AND (:excludeId IS NULL OR a.id <> :excludeId)
            """)
    boolean existsActiveAchievementForStudent(
            @Param("studentId") Long studentId,
            @Param("achievementCode") String achievementCode,
            @Param("excludeId") Long excludeId
    );

    @Query("""
            SELECT COUNT(a) FROM ExtraApplication a
            WHERE a.deletedAt IS NULL
              AND a.achievementCode = :achievementCode
              AND a.status NOT IN ('WITHDRAWN', 'REJECTED')
              AND (:excludeId IS NULL OR a.id <> :excludeId)
            """)
    long countActiveByAchievementCode(
            @Param("achievementCode") String achievementCode,
            @Param("excludeId") Long excludeId
    );

    @Query("""
            SELECT a FROM ExtraApplication a
            WHERE a.deletedAt IS NULL
              AND (:academicYear IS NULL OR a.academicYear = :academicYear)
              AND (:status IS NULL OR a.status = :status)
              AND (:scoreType IS NULL OR a.scoreType = :scoreType)
            """)
    Page<ExtraApplication> searchAll(
            @Param("academicYear") String academicYear,
            @Param("status") String status,
            @Param("scoreType") String scoreType,
            Pageable pageable
    );

    @Query("""
            SELECT a FROM ExtraApplication a
            WHERE a.deletedAt IS NULL
              AND a.studentId IN :studentIds
              AND (:academicYear IS NULL OR a.academicYear = :academicYear)
              AND (:status IS NULL OR a.status = :status)
              AND (:scoreType IS NULL OR a.scoreType = :scoreType)
            """)
    Page<ExtraApplication> searchInStudents(
            @Param("studentIds") Collection<Long> studentIds,
            @Param("academicYear") String academicYear,
            @Param("status") String status,
            @Param("scoreType") String scoreType,
            Pageable pageable
    );

    List<ExtraApplication> findByStudentIdInAndAcademicYearAndStatusAndWithdrawalStatusAndDeletedAtIsNull(
            Collection<Long> studentIds,
            String academicYear,
            String status,
            String withdrawalStatus
    );
}
