package com.studenteval.module.extra.dto;

import com.studenteval.common.enums.EducationLevel;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ExtraTemplateListItemResponse(
        Long id,
        EducationLevel educationLevel,
        String name,
        String scoreType,
        BigDecimal maxScore,
        String description,
        String proofRequirement,
        String status,
        LocalDateTime createdAt
) {
}
