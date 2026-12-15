package com.studenteval.common.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "统一接口响应包装")
public record ApiResponse<T>(
        @Schema(description = "业务状态码，0 表示成功") int code,
        @Schema(description = "提示信息") String message,
        @Schema(description = "响应数据") T data
) {
    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(0, "success", data);
    }

    public static <T> ApiResponse<T> ok(String message, T data) {
        return new ApiResponse<>(0, message, data);
    }

    public static ApiResponse<Void> error(int code, String message) {
        return new ApiResponse<>(code, message, null);
    }
}
