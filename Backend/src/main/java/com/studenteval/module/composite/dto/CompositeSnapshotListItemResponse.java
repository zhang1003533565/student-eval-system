package com.studenteval.module.composite.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record CompositeSnapshotListItemResponse(
        Long id,
        String academicYear,
        String scopeType,
        String className,
        Long studentId,
        String studentNo,
        String studentName,
        String grade,
        Integer rankNo,
        BigDecimal moralBaseScore,
        BigDecimal moralExtraScore,
        BigDecimal intellectualBaseScore,
        BigDecimal intellectualExtraScore,
        BigDecimal physicalBaseScore,
        BigDecimal physicalExtraScore,
        BigDecimal totalScore,
        String dimensionScoresJson,
        LocalDateTime updatedAt
) {
}
