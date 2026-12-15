package com.studenteval.module.org.dto;

import com.studenteval.common.enums.EducationLevel;
import com.studenteval.common.enums.RoleCode;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Schema(description = "新建学生学籍请求（自动创建对应登录账号）")
public record CreateOrgStudentRequest(
        @Schema(description = "学号（同时作为默认登录账号）")
        @NotBlank(message = "学号不能为空")
        @Size(max = 64, message = "学号不能超过 64 位")
        String studentNo,

        @Schema(description = "学生姓名")
        @NotBlank(message = "姓名不能为空")
        @Size(max = 64, message = "姓名不能超过 64 位")
        String name,

        @Schema(description = "所属班级 ID")
        @NotNull(message = "所属班级不能为空")
        Long classId,

        @Schema(description = "负责辅导员用户 ID（不传则默认继承班级辅导员）")
        Long teacherId,

        @Schema(description = "研究生导师用户 ID（本科留空）")
        Long advisorId,

        @Schema(description = "培养层次：UNDERGRAD / MASTER / PHD（不传则默认继承班级培养层次）")
        EducationLevel educationLevel,

        @Schema(description = "联系电话")
        @Size(max = 30, message = "联系电话不能超过 30 位")
        String phone,

        @Schema(description = "账号角色：STUDENT 或 COMMITTEE（默认 STUDENT）")
        RoleCode accountRole,

        @Schema(description = "初始密码（不传默认使用学号）")
        String initialPassword
) {
}
