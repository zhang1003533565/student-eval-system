package com.studenteval.module.score.controller;

import com.studenteval.common.dto.ApiResponse;
import com.studenteval.common.dto.PageResponse;
import com.studenteval.module.score.dto.ScoreImportBatchDetailResponse;
import com.studenteval.module.score.dto.ScoreImportBatchListItemResponse;
import com.studenteval.module.score.dto.ScoreImportRequest;
import com.studenteval.module.score.dto.ScoreImportUndoResponse;
import com.studenteval.module.score.service.ScoreImportService;
import com.studenteval.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@Tag(name = "Score Imports", description = "成绩批量导入与可撤销审计接口")
@RestController
@RequestMapping("/api/score/imports")
public class ScoreImportController {

    private final ScoreImportService scoreImportService;

    public ScoreImportController(ScoreImportService scoreImportService) {
        this.scoreImportService = scoreImportService;
    }

    @Operation(summary = "分页查询成绩导入批次", description = "允许角色：ADMIN / TEACHER（辅导员仅看本人批次）")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    @GetMapping
    public ApiResponse<PageResponse<ScoreImportBatchListItemResponse>> listBatches(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ApiResponse.ok(scoreImportService.listBatches(SecurityUtils.requireCurrentUser(), page, size));
    }

    @Operation(summary = "查询导入批次明细", description = "允许角色：ADMIN / TEACHER（辅导员仅看本人批次）")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    @GetMapping("/{batchId}")
    public ApiResponse<ScoreImportBatchDetailResponse> getBatchDetail(@PathVariable String batchId) {
        return ApiResponse.ok(scoreImportService.getBatchDetail(SecurityUtils.requireCurrentUser(), batchId));
    }

    @Operation(summary = "结构化批量导入单科成绩", description = "允许角色：ADMIN / TEACHER；自动留痕并支持整批撤销")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    @PostMapping
    public ApiResponse<ScoreImportBatchDetailResponse> importScores(@Valid @RequestBody ScoreImportRequest request) {
        return ApiResponse.ok("成绩批量导入完成", scoreImportService.importScores(SecurityUtils.requireCurrentUser(), request));
    }

    @Operation(summary = "CSV 文件批量导入单科成绩", description = "允许角色：ADMIN / TEACHER；列格式：学号,科目名,成绩")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    @PostMapping(value = "/csv", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<ScoreImportBatchDetailResponse> importCsv(
            @RequestParam String semester,
            @RequestParam(required = false) String className,
            @RequestParam("file") MultipartFile file
    ) {
        return ApiResponse.ok("CSV 成绩导入完成", scoreImportService.importCsv(
                SecurityUtils.requireCurrentUser(), semester, className, file
        ));
    }

    @Operation(summary = "撤销成绩导入批次", description = "允许角色：ADMIN / TEACHER；防重复撤销并严格回滚分数")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    @PostMapping("/{batchId}/undo")
    public ApiResponse<ScoreImportUndoResponse> undoBatch(@PathVariable String batchId) {
        return ApiResponse.ok("成绩导入批次已撤销", scoreImportService.undoBatch(SecurityUtils.requireCurrentUser(), batchId));
    }
}
