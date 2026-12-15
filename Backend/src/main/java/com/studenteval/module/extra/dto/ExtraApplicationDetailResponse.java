package com.studenteval.module.extra.dto;

import java.time.LocalDateTime;
import java.util.List;

public record ExtraApplicationDetailResponse(
        ExtraApplicationListItemResponse application,
        String detailDesc,
        LocalDateTime awardTime,
        String proofText,
        String proofFilesJson,
        List<EventNode> events
) {
    public record EventNode(
            Long id,
            int revisionNo,
            String eventType,
            String fromStatus,
            String toStatus,
            String reviewStage,
            Long operatorId,
            String operatorName,
            String operatorRole,
            String comment,
            LocalDateTime occurredAt
    ) {}
}
