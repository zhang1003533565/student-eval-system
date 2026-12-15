package com.studenteval.module.extra.dto;

import jakarta.validation.constraints.NotBlank;

public record ReviewExtraApplicationRequest(
        @NotBlank(message = "审批动作不能为空（APPROVE / RETURN / REJECT）")
        String action,
        String comment
) {
}
