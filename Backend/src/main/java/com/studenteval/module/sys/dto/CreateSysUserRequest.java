package com.studenteval.module.sys.dto;

import com.studenteval.common.enums.RoleCode;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Schema(description = "创建系统账号请求")
public record CreateSysUserRequest(
        @Schema(description = "登录账号")
        @NotBlank(message = "用户名不能为空")
        @Size(max = 64, message = "用户名不能超过 64 位")
        String username,

        @Schema(description = "初始密码")
        @NotBlank(message = "密码不能为空")
        @Size(min = 6, max = 64, message = "密码长度须在 6-64 位之间")
        String password,

        @Schema(description = "显示姓名/昵称")
        @NotBlank(message = "姓名不能为空")
        @Size(max = 64, message = "姓名不能超过 64 位")
        String nickname,

        @Schema(description = "角色编码")
        @NotNull(message = "角色不能为空")
        RoleCode role
) {
}
