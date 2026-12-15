package com.studenteval.module.score.repository;

import com.studenteval.module.score.entity.ScoreImportResource;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ScoreImportResourceRepository extends JpaRepository<ScoreImportResource, Long> {
    List<ScoreImportResource> findByBatchIdAndDeletedAtIsNull(String batchId);
}
