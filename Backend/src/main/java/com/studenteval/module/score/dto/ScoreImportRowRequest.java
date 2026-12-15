package com.studenteval.module.score.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record ScoreImportRowRequest(
        @NotBlank(message = "学号不能为空")
        String studentNo,
        @NotBlank(message = "科目名称不能为空")
        String subjectName,
        @NotNull(message = "成绩不能为空")
        @DecimalMin(value = "0.00", message = "成绩不能小于0")
        @DecimalMax(value = "150.00", message = "成绩不能大于150")
        BigDecimal score
) {
}
