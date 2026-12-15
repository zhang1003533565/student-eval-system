package com.studenteval.module.sys.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "修改密码请求")
public record ChangePasswordRequest(
        @Schema(description = "原密码")
        @NotBlank(message = "原密码不能为空")
        String oldPassword,

        @Schema(description = "新密码（至少 6 位）")
        @NotBlank(message = "新密码不能为空")
        @Size(min = 6, max = 64, message = "新密码长度须在 6-64 位之间")
        String newPassword
) {
}
