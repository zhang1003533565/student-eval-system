package com.studenteval.module.composite.dto;

import com.studenteval.common.enums.EducationLevel;

import java.time.LocalDateTime;

public record RefreshCompositeSnapshotResponse(
        Long refreshLogId,
        String academicYear,
        EducationLevel educationLevel,
        int refreshCount,
        LocalDateTime refreshedAt
) {
}
