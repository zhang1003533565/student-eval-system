package com.studenteval.module.sys.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "系统用户列表项")
public record SysUserListItemResponse(
        Long id,
        String username,
        String nickname,
        String role,
        boolean passwordResetRequired,
        LocalDateTime createdAt
) {
}
