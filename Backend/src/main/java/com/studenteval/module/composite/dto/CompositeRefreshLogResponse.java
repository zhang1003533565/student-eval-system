package com.studenteval.module.composite.dto;

import java.time.LocalDateTime;

public record CompositeRefreshLogResponse(
        Long id,
        String academicYear,
        String scopeType,
        Long scopeOwnerId,
        Long updatedByUserId,
        String updatedByName,
        String updatedByRole,
        int refreshCount,
        LocalDateTime createdAt
) {
}
