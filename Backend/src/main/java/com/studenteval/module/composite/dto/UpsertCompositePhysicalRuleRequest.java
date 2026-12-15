package com.studenteval.module.composite.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record UpsertCompositePhysicalRuleRequest(
        @NotBlank(message = "学年不能为空")
        String academicYear,
        @NotBlank(message = "班级名称不能为空")
        String className,
        @NotNull(message = "开关状态不能为空")
        Boolean fullScoreEnabled
) {
}
