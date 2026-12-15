package com.studenteval.module.org.dto;

import com.studenteval.common.enums.EducationLevel;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Schema(description = "班级新增/编辑请求")
public record OrgClassRequest(
        @Schema(description = "所属学院 ID")
        @NotNull(message = "所属学院不能为空")
        Long collegeId,

        @Schema(description = "所属专业 ID")
        @NotNull(message = "所属专业不能为空")
        Long majorId,

        @Schema(description = "负责辅导员用户 ID")
        Long teacherId,

        @Schema(description = "班级名称")
        @NotBlank(message = "班级名称不能为空")
        @Size(max = 128, message = "班级名称不能超过 128 字")
        String name,

        @Schema(description = "年级，如 2024级")
        @NotBlank(message = "年级不能为空")
        @Size(max = 32, message = "年级不能超过 32 字")
        String grade,

        @Schema(description = "培养层次：UNDERGRAD / MASTER / PHD")
        @NotNull(message = "培养层次不能为空")
        EducationLevel educationLevel,

        @Schema(description = "状态：ACTIVE / DISABLED")
        String status
) {
}
