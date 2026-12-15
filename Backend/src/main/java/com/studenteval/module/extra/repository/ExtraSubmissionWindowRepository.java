package com.studenteval.module.extra.repository;

import com.studenteval.module.extra.entity.ExtraSubmissionWindow;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ExtraSubmissionWindowRepository extends JpaRepository<ExtraSubmissionWindow, Long> {
    Optional<ExtraSubmissionWindow> findByIdAndDeletedAtIsNull(Long id);
    List<ExtraSubmissionWindow> findByPeriodIdAndDeletedAtIsNullOrderByIdAsc(Long periodId);
    List<ExtraSubmissionWindow> findByClassNameAndEnabledTrueAndDeletedAtIsNull(String className);
}
