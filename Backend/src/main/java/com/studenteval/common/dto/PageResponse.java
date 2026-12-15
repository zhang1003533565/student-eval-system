package com.studenteval.common.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.data.domain.Page;

import java.util.List;

@Schema(description = "统一分页响应")
public record PageResponse<T>(
        @Schema(description = "当前页数据") List<T> items,
        @Schema(description = "总记录数") long total,
        @Schema(description = "当前页码（从 1 开始）") int page,
        @Schema(description = "每页条数") int size
) {
    public static <T> PageResponse<T> from(Page<T> springPage) {
        return new PageResponse<>(
                springPage.getContent(),
                springPage.getTotalElements(),
                springPage.getNumber() + 1,
                springPage.getSize()
        );
    }
}
