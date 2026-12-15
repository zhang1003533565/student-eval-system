package com.studenteval.module.sys.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "系统用户下拉选项")
public record SysUserOptionResponse(
        Long id,
        String username,
        String nickname,
        String role
) {
}
