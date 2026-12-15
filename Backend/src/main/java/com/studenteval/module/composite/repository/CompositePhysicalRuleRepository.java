package com.studenteval.module.composite.repository;

import com.studenteval.module.composite.entity.CompositePhysicalRule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CompositePhysicalRuleRepository extends JpaRepository<CompositePhysicalRule, Long> {
    List<CompositePhysicalRule> findByAcademicYearAndDeletedAtIsNull(String academicYear);
    Optional<CompositePhysicalRule> findByAcademicYearAndClassNameAndDeletedAtIsNull(String academicYear, String className);
}
