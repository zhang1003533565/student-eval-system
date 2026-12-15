package com.studenteval.module.extra.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public record CreateExtraWindowRequest(
        @NotNull(message = "申报周期ID不能为空")
        Long periodId,
        @NotBlank(message = "班级名称不能为空")
        String className,
        Boolean enabled,
        @NotNull(message = "窗口开始时间不能为空")
        LocalDateTime startTime,
        @NotNull(message = "窗口结束时间不能为空")
        LocalDateTime endTime
) {
}
