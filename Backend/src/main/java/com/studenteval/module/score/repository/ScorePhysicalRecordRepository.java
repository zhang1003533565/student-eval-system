package com.studenteval.module.score.repository;

import com.studenteval.module.score.entity.ScorePhysicalRecord;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ScorePhysicalRecordRepository extends JpaRepository<ScorePhysicalRecord, Long> {
}
