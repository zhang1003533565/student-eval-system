package com.studenteval.module.composite.dto;

import com.studenteval.common.enums.EducationLevel;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record UpsertCompositeWeightRequest(
        @NotNull(message = "培养层次不能为空")
        EducationLevel educationLevel,
        @NotNull @DecimalMin("0.0000") @DecimalMax("1.0000")
        BigDecimal moralBaseWeight,
        @NotNull @DecimalMin("0.0000") @DecimalMax("1.0000")
        BigDecimal moralExtraWeight,
        @NotNull @DecimalMin("0.0000") @DecimalMax("1.0000")
        BigDecimal intellectualBaseWeight,
        @NotNull @DecimalMin("0.0000") @DecimalMax("1.0000")
        BigDecimal intellectualExtraWeight,
        @NotNull @DecimalMin("0.0000") @DecimalMax("1.0000")
        BigDecimal physicalBaseWeight,
        @NotNull @DecimalMin("0.0000") @DecimalMax("1.0000")
        BigDecimal physicalExtraWeight
) {
}
