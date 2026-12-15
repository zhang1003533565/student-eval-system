package com.studenteval.module.score.repository;

import com.studenteval.module.score.entity.ScoreImportBatch;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ScoreImportBatchRepository extends JpaRepository<ScoreImportBatch, String> {
    Page<ScoreImportBatch> findByDeletedAtIsNull(Pageable pageable);
    Page<ScoreImportBatch> findByCreatedByUserIdAndDeletedAtIsNull(Long createdByUserId, Pageable pageable);
    Optional<ScoreImportBatch> findByIdAndDeletedAtIsNull(String id);
}
