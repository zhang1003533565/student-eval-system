package com.studenteval.module.score.dto;

public record ScoreImportUndoResponse(
        String batchId,
        boolean undone,
        int rolledBackCount,
        int deletedCount,
        String notice
) {
}
