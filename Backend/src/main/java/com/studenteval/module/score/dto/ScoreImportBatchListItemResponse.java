package com.studenteval.module.score.dto;

import java.time.LocalDateTime;

public record ScoreImportBatchListItemResponse(
        String id,
        String semester,
        String className,
        int createdScoreCount,
        int updatedScoreCount,
        int unchangedScoreCount,
        int errorCount,
        boolean undone,
        Long createdByUserId,
        String createdByName,
        String createdByRole,
        LocalDateTime createdAt
) {
}
