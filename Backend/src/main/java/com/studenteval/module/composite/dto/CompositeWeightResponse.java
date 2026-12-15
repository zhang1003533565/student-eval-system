package com.studenteval.module.composite.dto;

import com.studenteval.common.enums.EducationLevel;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record CompositeWeightResponse(
        Long id,
        EducationLevel educationLevel,
        BigDecimal moralBaseWeight,
        BigDecimal moralExtraWeight,
        BigDecimal intellectualBaseWeight,
        BigDecimal intellectualExtraWeight,
        BigDecimal physicalBaseWeight,
        BigDecimal physicalExtraWeight,
        LocalDateTime updatedAt
) {
}
