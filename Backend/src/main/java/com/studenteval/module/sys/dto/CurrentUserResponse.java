package com.studenteval.module.sys.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "当前登录用户信息")
public record CurrentUserResponse(
        @Schema(description = "用户 ID") Long userId,
        @Schema(description = "登录账号") String username,
        @Schema(description = "姓名/昵称") String nickname,
        @Schema(description = "角色编码") String role,
        @Schema(description = "头像地址") String avatarUrl,
        @Schema(description = "是否需要首次改密") boolean passwordResetRequired,
        @Schema(description = "关联学生 ID（仅学生/班委角色）") Long studentId
) {
}
