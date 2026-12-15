package com.studenteval.module.extra.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.List;

public record CreateExtraTemplateItemRequest(
        @NotBlank(message = "细项名称不能为空")
        String itemName,
        String description,
        Integer maxAuthors,
        Integer sameEventMaxCount,
        String scoreDirection,
        List<@Valid LevelRuleInput> levelRules,
        List<@Valid AuthorRuleInput> authorRules
) {
    public record LevelRuleInput(
            @NotBlank(message = "级别名称不能为空")
            String levelName,
            @NotNull(message = "级别分值不能为空")
            BigDecimal score
    ) {}

    public record AuthorRuleInput(
            @NotBlank(message = "作者顺位名称不能为空")
            String authorLabel,
            String mode,
            BigDecimal ratio,
            BigDecimal fixedScore
    ) {}
}
