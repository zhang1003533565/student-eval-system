package com.studenteval.module.extra.dto;

import java.time.LocalDateTime;

public record ExtraWindowResponse(
        Long id,
        Long periodId,
        String className,
        Long teacherId,
        boolean enabled,
        LocalDateTime startTime,
        LocalDateTime endTime
) {
}
