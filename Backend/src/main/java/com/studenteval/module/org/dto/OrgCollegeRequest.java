package com.studenteval.module.org.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "学院新增/编辑请求")
public record OrgCollegeRequest(
        @Schema(description = "学院名称")
        @NotBlank(message = "学院名称不能为空")
        @Size(max = 128, message = "学院名称不能超过 128 字")
        String name,

        @Schema(description = "状态：ACTIVE / DISABLED")
        String status
) {
}
