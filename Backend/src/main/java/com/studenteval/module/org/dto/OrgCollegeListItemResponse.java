package com.studenteval.module.org.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "学院列表项")
public record OrgCollegeListItemResponse(
        Long id,
        String name,
        String status,
        LocalDateTime createdAt
) {
}
