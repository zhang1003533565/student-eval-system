package com.studenteval.module.score.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ScoreSubjectRecordListItemResponse(
        Long id,
        Long studentId,
        String studentNo,
        String studentName,
        Long classId,
        String className,
        Long subjectId,
        String subjectName,
        String semester,
        BigDecimal score,
        LocalDateTime updatedAt
) {
}
