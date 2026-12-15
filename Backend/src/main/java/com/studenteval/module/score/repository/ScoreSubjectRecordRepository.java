package com.studenteval.module.score.repository;

import com.studenteval.module.score.entity.ScoreSubjectRecord;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ScoreSubjectRecordRepository extends JpaRepository<ScoreSubjectRecord, Long> {
    boolean existsByStudentIdAndDeletedAtIsNull(Long studentId);
    boolean existsBySubjectIdAndDeletedAtIsNull(Long subjectId);
    Optional<ScoreSubjectRecord> findByIdAndDeletedAtIsNull(Long id);
    Optional<ScoreSubjectRecord> findByStudentIdAndSubjectIdAndSemester(Long studentId, Long subjectId, String semester);
    List<ScoreSubjectRecord> findByStudentIdInAndSemesterStartingWithAndDeletedAtIsNull(Collection<Long> studentIds, String semesterPrefix);

    @Query("""
            SELECT r FROM ScoreSubjectRecord r
            WHERE r.deletedAt IS NULL
              AND (:studentId IS NULL OR r.studentId = :studentId)
              AND (:subjectId IS NULL OR r.subjectId = :subjectId)
              AND (:semester IS NULL OR r.semester = :semester)
            """)
    Page<ScoreSubjectRecord> searchAll(
            @Param("studentId") Long studentId,
            @Param("subjectId") Long subjectId,
            @Param("semester") String semester,
            Pageable pageable
    );

    @Query("""
            SELECT r FROM ScoreSubjectRecord r
            WHERE r.deletedAt IS NULL
              AND r.studentId IN :studentIds
              AND (:studentId IS NULL OR r.studentId = :studentId)
              AND (:subjectId IS NULL OR r.subjectId = :subjectId)
              AND (:semester IS NULL OR r.semester = :semester)
            """)
    Page<ScoreSubjectRecord> searchInStudents(
            @Param("studentIds") Collection<Long> studentIds,
            @Param("studentId") Long studentId,
            @Param("subjectId") Long subjectId,
            @Param("semester") String semester,
            Pageable pageable
    );
}
