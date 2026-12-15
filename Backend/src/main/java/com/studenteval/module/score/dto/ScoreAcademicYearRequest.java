package com.studenteval.module.score.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ScoreAcademicYearRequest(
        @NotBlank(message = "学年名称不能为空")
        @Size(max = 32, message = "学年名称最长32字符")
        String name,
        String status,
        Boolean isCurrent
) {
}
