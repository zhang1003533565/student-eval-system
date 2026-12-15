package com.studenteval.module.extra.dto;

import com.studenteval.common.enums.EducationLevel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public record CreateExtraPeriodRequest(
        @NotBlank(message = "学年不能为空")
        String academicYear,
        @NotNull(message = "培养层次不能为空")
        EducationLevel educationLevel,
        @NotBlank(message = "周期名称不能为空")
        String displayName,
        String periodType,
        Integer periodNo,
        @NotNull(message = "开始时间不能为空")
        LocalDateTime startTime,
        @NotNull(message = "结束时间不能为空")
        LocalDateTime endTime
) {
}
