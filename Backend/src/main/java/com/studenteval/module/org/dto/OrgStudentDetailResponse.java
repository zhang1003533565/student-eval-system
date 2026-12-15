package com.studenteval.module.org.dto;

import com.studenteval.common.enums.EducationLevel;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "学生学籍详情")
public record OrgStudentDetailResponse(
        Long id,
        Long userId,
        String username,
        String studentNo,
        String name,
        Long collegeId,
        String collegeName,
        Long majorId,
        String majorName,
        Long classId,
        String className,
        String grade,
        Long teacherId,
        String teacherName,
        Long advisorId,
        String advisorName,
        EducationLevel educationLevel,
        String phone,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
