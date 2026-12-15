package com.studenteval.module.composite.repository;

import com.studenteval.module.composite.entity.CompositeRefreshLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CompositeRefreshLogRepository extends JpaRepository<CompositeRefreshLog, Long> {
    Page<CompositeRefreshLog> findByDeletedAtIsNull(Pageable pageable);
}
