package com.studenteval.module.extra.dto;

import com.studenteval.common.enums.EducationLevel;

import java.time.LocalDateTime;

public record ExtraPeriodListItemResponse(
        Long id,
        String batchCode,
        String academicYear,
        EducationLevel educationLevel,
        Long teacherId,
        String periodType,
        Integer periodNo,
        String displayName,
        LocalDateTime startTime,
        LocalDateTime endTime,
        String status,
        LocalDateTime createdAt
) {
}
