package com.studenteval.module.org.dto;

import com.studenteval.common.enums.EducationLevel;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "学生学籍列表项")
public record OrgStudentListItemResponse(
        Long id,
        Long userId,
        String studentNo,
        String name,
        Long classId,
        String className,
        String grade,
        Long teacherId,
        String teacherName,
        Long advisorId,
        String advisorName,
        EducationLevel educationLevel,
        String phone,
        LocalDateTime createdAt
) {
}
