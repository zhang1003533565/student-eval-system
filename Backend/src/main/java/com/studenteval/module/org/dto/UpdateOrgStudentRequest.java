package com.studenteval.module.org.dto;

import com.studenteval.common.enums.EducationLevel;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Schema(description = "更新学生学籍请求")
public record UpdateOrgStudentRequest(
        @Schema(description = "学生姓名")
        @NotBlank(message = "姓名不能为空")
        @Size(max = 64, message = "姓名不能超过 64 位")
        String name,

        @Schema(description = "所属班级 ID")
        @NotNull(message = "所属班级不能为空")
        Long classId,

        @Schema(description = "负责辅导员用户 ID")
        Long teacherId,

        @Schema(description = "研究生导师用户 ID（本科留空）")
        Long advisorId,

        @Schema(description = "培养层次：UNDERGRAD / MASTER / PHD")
        @NotNull(message = "培养层次不能为空")
        EducationLevel educationLevel,

        @Schema(description = "联系电话")
        @Size(max = 30, message = "联系电话不能超过 30 位")
        String phone
) {
}
