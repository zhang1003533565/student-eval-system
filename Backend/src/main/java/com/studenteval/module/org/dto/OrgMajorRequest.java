package com.studenteval.module.org.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Schema(description = "专业新增/编辑请求")
public record OrgMajorRequest(
        @Schema(description = "所属学院 ID")
        @NotNull(message = "所属学院不能为空")
        Long collegeId,

        @Schema(description = "专业名称")
        @NotBlank(message = "专业名称不能为空")
        @Size(max = 128, message = "专业名称不能超过 128 字")
        String name,

        @Schema(description = "状态：ACTIVE / DISABLED")
        String status
) {
}
