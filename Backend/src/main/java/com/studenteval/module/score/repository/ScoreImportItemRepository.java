package com.studenteval.module.score.repository;

import com.studenteval.module.score.entity.ScoreImportItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ScoreImportItemRepository extends JpaRepository<ScoreImportItem, Long> {
    List<ScoreImportItem> findByBatchIdAndDeletedAtIsNullOrderByIdAsc(String batchId);
}
