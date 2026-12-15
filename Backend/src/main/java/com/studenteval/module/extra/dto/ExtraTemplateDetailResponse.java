package com.studenteval.module.extra.dto;

import java.math.BigDecimal;
import java.util.List;

public record ExtraTemplateDetailResponse(
        ExtraTemplateListItemResponse template,
        List<ItemNode> items
) {
    public record ItemNode(
            Long id,
            String itemName,
            String description,
            Integer maxAuthors,
            Integer sameEventMaxCount,
            String scoreDirection,
            List<LevelRuleNode> levelRules,
            List<AuthorRuleNode> authorRules
    ) {}

    public record LevelRuleNode(
            Long id,
            String levelName,
            BigDecimal score
    ) {}

    public record AuthorRuleNode(
            Long id,
            Long levelRuleId,
            String authorLabel,
            String mode,
            BigDecimal ratio,
            BigDecimal fixedScore
    ) {}
}
