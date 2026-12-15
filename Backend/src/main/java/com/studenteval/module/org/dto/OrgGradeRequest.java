package com.studenteval.module.org.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "年级新增/编辑请求")
public record OrgGradeRequest(
        @Schema(description = "年级名称，如 2024级")
        @NotBlank(message = "年级名称不能为空")
        @Size(max = 32, message = "年级名称不能超过 32 字")
        String name,

        @Schema(description = "状态：ACTIVE / DISABLED")
        String status
) {
}
