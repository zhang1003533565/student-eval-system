package com.studenteval.module.score.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record UpsertScoreSubjectRecordRequest(
        @NotNull(message = "学生ID不能为空")
        Long studentId,
        @NotNull(message = "科目ID不能为空")
        Long subjectId,
        @NotBlank(message = "学期不能为空")
        String semester,
        @NotNull(message = "成绩不能为空")
        @DecimalMin(value = "0.00", message = "成绩不能小于0")
        @DecimalMax(value = "150.00", message = "成绩不能大于150")
        BigDecimal score
) {
}
