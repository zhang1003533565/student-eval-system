package com.studenteval.module.org.repository;

import com.studenteval.common.enums.EducationLevel;
import com.studenteval.module.org.entity.OrgClass;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface OrgClassRepository extends JpaRepository<OrgClass, Long> {
    Optional<OrgClass> findByIdAndDeletedAtIsNull(Long id);
    boolean existsByMajorIdAndDeletedAtIsNull(Long majorId);
    boolean existsByCollegeIdAndDeletedAtIsNull(Long collegeId);
    boolean existsByGradeAndDeletedAtIsNull(String grade);
    boolean existsByNameAndGradeAndDeletedAtIsNull(String name, String grade);
    boolean existsByNameAndGradeAndIdNotAndDeletedAtIsNull(String name, String grade, Long id);
    List<OrgClass> findByTeacherIdAndDeletedAtIsNull(Long teacherId);
    List<OrgClass> findByIdInAndDeletedAtIsNull(Collection<Long> ids);

    @Query("""
            SELECT c FROM OrgClass c
            WHERE c.deletedAt IS NULL
              AND (:collegeId IS NULL OR c.collegeId = :collegeId)
              AND (:majorId IS NULL OR c.majorId = :majorId)
              AND (:grade IS NULL OR c.grade = :grade)
              AND (:educationLevel IS NULL OR c.educationLevel = :educationLevel)
              AND (:teacherId IS NULL OR c.teacherId = :teacherId)
              AND (:keyword IS NULL OR LOWER(c.name) LIKE LOWER(CONCAT('%', :keyword, '%')))
            """)
    Page<OrgClass> search(
            @Param("collegeId") Long collegeId,
            @Param("majorId") Long majorId,
            @Param("grade") String grade,
            @Param("educationLevel") EducationLevel educationLevel,
            @Param("teacherId") Long teacherId,
            @Param("keyword") String keyword,
            Pageable pageable
    );
}
