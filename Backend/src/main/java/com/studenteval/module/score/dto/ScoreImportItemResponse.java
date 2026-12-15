package com.studenteval.module.score.dto;

import java.math.BigDecimal;

public record ScoreImportItemResponse(
        Long id,
        Long scoreId,
        String actionType,
        BigDecimal previousScore,
        BigDecimal currentScore,
        Long studentId,
        String studentNo,
        String studentName,
        Long subjectId,
        String subjectName,
        String semester
) {
}
