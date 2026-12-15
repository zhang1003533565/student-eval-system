package com.studenteval.module.score.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ScoreSubjectRequest(
        @NotBlank(message = "科目名称不能为空")
        @Size(max = 128, message = "科目名称最长128字符")
        String subjectName,
        @Size(max = 64, message = "科目类别最长64字符")
        String category
) {
}
