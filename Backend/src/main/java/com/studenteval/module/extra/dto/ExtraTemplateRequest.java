package com.studenteval.module.extra.dto;

import com.studenteval.common.enums.EducationLevel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record ExtraTemplateRequest(
        @NotNull(message = "培养层次不能为空")
        EducationLevel educationLevel,
        @NotBlank(message = "模板名称不能为空")
        String name,
        @NotBlank(message = "加分类别不能为空")
        String scoreType,
        BigDecimal maxScore,
        String description,
        String proofRequirement,
        String status
) {
}
