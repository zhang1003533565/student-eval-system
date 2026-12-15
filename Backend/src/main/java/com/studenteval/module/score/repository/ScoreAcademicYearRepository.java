package com.studenteval.module.score.repository;

import com.studenteval.module.score.entity.ScoreAcademicYear;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ScoreAcademicYearRepository extends JpaRepository<ScoreAcademicYear, Long> {
    Page<ScoreAcademicYear> findByDeletedAtIsNull(Pageable pageable);
    Optional<ScoreAcademicYear> findByIdAndDeletedAtIsNull(Long id);
    boolean existsByNameAndDeletedAtIsNull(String name);
    boolean existsByNameAndIdNotAndDeletedAtIsNull(String name, Long id);
    List<ScoreAcademicYear> findByIsCurrentTrueAndDeletedAtIsNull();
}
