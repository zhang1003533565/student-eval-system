package com.studenteval.module.sys.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "登录响应")
public record LoginResponse(
        @Schema(description = "JWT Access Token") String token,
        @Schema(description = "当前登录用户信息") CurrentUserResponse user
) {
}
