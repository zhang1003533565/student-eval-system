package com.studenteval.module.extra.repository;

import com.studenteval.module.extra.entity.ExtraApplicationEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ExtraApplicationEventRepository extends JpaRepository<ExtraApplicationEvent, Long> {
    List<ExtraApplicationEvent> findByApplicationIdAndDeletedAtIsNullOrderByOccurredAtAscIdAsc(Long applicationId);
}
