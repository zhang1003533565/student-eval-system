package com.studenteval.module.org.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "专业列表项")
public record OrgMajorListItemResponse(
        Long id,
        Long collegeId,
        String collegeName,
        String name,
        String status,
        LocalDateTime createdAt
) {
}
