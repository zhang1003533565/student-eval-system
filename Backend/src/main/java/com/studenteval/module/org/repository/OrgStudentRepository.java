package com.studenteval.module.org.repository;

import com.studenteval.common.enums.EducationLevel;
import com.studenteval.module.org.entity.OrgStudent;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface OrgStudentRepository extends JpaRepository<OrgStudent, Long> {
    Optional<OrgStudent> findByIdAndDeletedAtIsNull(Long id);
    Optional<OrgStudent> findByStudentNoAndDeletedAtIsNull(String studentNo);
    Optional<OrgStudent> findByUserIdAndDeletedAtIsNull(Long userId);
    List<OrgStudent> findByIdInAndDeletedAtIsNull(Collection<Long> ids);
    List<OrgStudent> findByClassIdAndDeletedAtIsNull(Long classId);
    List<OrgStudent> findByEducationLevelAndDeletedAtIsNull(EducationLevel educationLevel);
    List<OrgStudent> findByEducationLevelAndClassIdAndDeletedAtIsNull(EducationLevel educationLevel, Long classId);
    boolean existsByStudentNoAndDeletedAtIsNull(String studentNo);
    boolean existsByStudentNoAndIdNotAndDeletedAtIsNull(String studentNo, Long id);
    boolean existsByClassIdAndDeletedAtIsNull(Long classId);

    @Query("""
            SELECT s.id FROM OrgStudent s
            WHERE s.deletedAt IS NULL
              AND (s.teacherId = :teacherId OR s.advisorId = :teacherId OR s.classId IN :managedClassIds)
            """)
    List<Long> findIdsByTeacherScope(
            @Param("teacherId") Long teacherId,
            @Param("managedClassIds") Collection<Long> managedClassIds
    );

    @Query("""
            SELECT s FROM OrgStudent s
            WHERE s.deletedAt IS NULL
              AND (:classId IS NULL OR s.classId = :classId)
              AND (:educationLevel IS NULL OR s.educationLevel = :educationLevel)
              AND (:keyword IS NULL OR LOWER(s.name) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(s.studentNo) LIKE LOWER(CONCAT('%', :keyword, '%')))
            """)
    Page<OrgStudent> searchAll(
            @Param("classId") Long classId,
            @Param("educationLevel") EducationLevel educationLevel,
            @Param("keyword") String keyword,
            Pageable pageable
    );

    @Query("""
            SELECT s FROM OrgStudent s
            WHERE s.deletedAt IS NULL
              AND (s.teacherId = :teacherId OR s.advisorId = :teacherId OR s.classId IN :managedClassIds)
              AND (:classId IS NULL OR s.classId = :classId)
              AND (:educationLevel IS NULL OR s.educationLevel = :educationLevel)
              AND (:keyword IS NULL OR LOWER(s.name) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(s.studentNo) LIKE LOWER(CONCAT('%', :keyword, '%')))
            """)
    Page<OrgStudent> searchByTeacherScope(
            @Param("teacherId") Long teacherId,
            @Param("managedClassIds") Collection<Long> managedClassIds,
            @Param("classId") Long classId,
            @Param("educationLevel") EducationLevel educationLevel,
            @Param("keyword") String keyword,
            Pageable pageable
    );

    @Query("""
            SELECT s FROM OrgStudent s
            WHERE s.deletedAt IS NULL
              AND s.id = :studentId
              AND (:educationLevel IS NULL OR s.educationLevel = :educationLevel)
              AND (:keyword IS NULL OR LOWER(s.name) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(s.studentNo) LIKE LOWER(CONCAT('%', :keyword, '%')))
            """)
    Page<OrgStudent> searchSelf(
            @Param("studentId") Long studentId,
            @Param("educationLevel") EducationLevel educationLevel,
            @Param("keyword") String keyword,
            Pageable pageable
    );
}
