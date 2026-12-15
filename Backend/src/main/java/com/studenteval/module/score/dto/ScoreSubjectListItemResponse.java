package com.studenteval.module.score.dto;

import java.time.LocalDateTime;

public record ScoreSubjectListItemResponse(
        Long id,
        String subjectName,
        String category,
        LocalDateTime createdAt
) {
}
