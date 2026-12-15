package com.studenteval.module.score.dto;

import java.time.LocalDateTime;

public record ScoreAcademicYearListItemResponse(
        Long id,
        String name,
        String status,
        boolean isCurrent,
        LocalDateTime createdAt
) {
}
