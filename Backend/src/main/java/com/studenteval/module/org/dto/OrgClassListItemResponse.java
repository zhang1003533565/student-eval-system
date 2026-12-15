package com.studenteval.module.org.dto;

import com.studenteval.common.enums.EducationLevel;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "班级列表项")
public record OrgClassListItemResponse(
        Long id,
        Long collegeId,
        String collegeName,
        Long majorId,
        String majorName,
        Long teacherId,
        String teacherName,
        String name,
        String grade,
        EducationLevel educationLevel,
        String status,
        LocalDateTime createdAt
) {
}
