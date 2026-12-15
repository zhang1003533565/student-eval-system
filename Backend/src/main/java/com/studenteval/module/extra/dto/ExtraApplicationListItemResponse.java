package com.studenteval.module.extra.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ExtraApplicationListItemResponse(
        Long id,
        Long studentId,
        String studentNo,
        String studentName,
        String className,
        String academicYear,
        String scoreType,
        Long templateId,
        String templateName,
        Long itemId,
        String itemName,
        String certName,
        String achievementCode,
        BigDecimal expectedScore,
        String status,
        String reviewStage,
        String committeeStatus,
        String teacherStatus,
        String withdrawalStatus,
        String returnReason,
        int currentRevisionNo,
        LocalDateTime updatedAt
) {
}
