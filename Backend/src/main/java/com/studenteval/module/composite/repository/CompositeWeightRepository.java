package com.studenteval.module.composite.repository;

import com.studenteval.common.enums.EducationLevel;
import com.studenteval.module.composite.entity.CompositeWeight;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CompositeWeightRepository extends JpaRepository<CompositeWeight, Long> {
    List<CompositeWeight> findByDeletedAtIsNullOrderByIdAsc();
    Optional<CompositeWeight> findByEducationLevelAndDeletedAtIsNull(EducationLevel educationLevel);
}
