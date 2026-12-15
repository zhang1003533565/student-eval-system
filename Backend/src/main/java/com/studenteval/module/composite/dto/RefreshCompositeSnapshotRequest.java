package com.studenteval.module.composite.dto;

import com.studenteval.common.enums.EducationLevel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record RefreshCompositeSnapshotRequest(
        @NotBlank(message = "学年不能为空")
        String academicYear,
        @NotNull(message = "培养层次不能为空（本研强隔离）")
        EducationLevel educationLevel,
        Long classId
) {
}
