package com.studenteval.module.extra.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public record CreateExtraApplicationRequest(
        @NotNull(message = "申报窗口ID不能为空")
        Long submissionWindowId,
        @NotNull(message = "加分模板ID不能为空")
        Long templateId,
        @NotNull(message = "模板细项ID不能为空")
        Long itemId,
        @NotNull(message = "级别规则ID不能为空")
        Long levelRuleId,
        Long authorRuleId,
        @NotBlank(message = "证书/成果名称不能为空")
        String certName,
        String achievementCode,
        String detailDesc,
        LocalDateTime awardTime,
        String proofText,
        String proofFilesJson
) {
}
