package com.studenteval.module.score.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record ScoreImportRequest(
        @NotBlank(message = "学期不能为空")
        String semester,
        String className,
        @NotEmpty(message = "导入成绩行不能为空")
        List<@Valid ScoreImportRowRequest> rows
) {
}
