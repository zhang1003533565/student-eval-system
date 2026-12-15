package com.studenteval.module.composite.controller;

import com.studenteval.common.dto.ApiResponse;
import com.studenteval.common.dto.PageResponse;
import com.studenteval.common.enums.EducationLevel;
import com.studenteval.module.composite.dto.CompositeRefreshLogResponse;
import com.studenteval.module.composite.dto.CompositeSnapshotListItemResponse;
import com.studenteval.module.composite.dto.CompositeWeightResponse;
import com.studenteval.module.composite.dto.RefreshCompositeSnapshotRequest;
import com.studenteval.module.composite.dto.RefreshCompositeSnapshotResponse;
import com.studenteval.module.composite.dto.UpsertCompositePhysicalRuleRequest;
import com.studenteval.module.composite.dto.UpsertCompositeWeightRequest;
import com.studenteval.module.composite.service.CompositeScoreService;
import com.studenteval.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Composite Evaluation", description = "综测权重配置、快照重算与本研隔离榜单接口")
@RestController
@RequestMapping("/api/composite")
public class CompositeScoreController {

    private final CompositeScoreService compositeScoreService;

    public CompositeScoreController(CompositeScoreService compositeScoreService) {
        this.compositeScoreService = compositeScoreService;
    }

    @Operation(summary = "查询各培养层次综测权重", description = "允许角色：ADMIN / TEACHER / COMMITTEE / STUDENT")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER','COMMITTEE','STUDENT')")
    @GetMapping("/weights")
    public ApiResponse<List<CompositeWeightResponse>> listWeights() {
        return ApiResponse.ok(compositeScoreService.listWeights());
    }

    @Operation(summary = "保存培养层次综测权重", description = "允许角色：ADMIN；按本/硕/博隔离，研究生允许体育权重为0")
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/weights")
    public ApiResponse<CompositeWeightResponse> upsertWeight(@Valid @RequestBody UpsertCompositeWeightRequest request) {
        return ApiResponse.ok("综测权重已保存", compositeScoreService.upsertWeight(request));
    }

    @Operation(summary = "配置体育满分班级规则", description = "允许角色：ADMIN / TEACHER")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    @PutMapping("/physical-rules")
    public ApiResponse<Void> upsertPhysicalRule(@Valid @RequestBody UpsertCompositePhysicalRuleRequest request) {
        compositeScoreService.upsertPhysicalRule(SecurityUtils.requireCurrentUser(), request);
        return ApiResponse.ok("体育满分规则已保存", null);
    }

    @Operation(summary = "分页查询综测快照榜单（只读快照不实时重算）", description = "允许角色：ADMIN / TEACHER / COMMITTEE / STUDENT（四角色行级范围）")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER','COMMITTEE','STUDENT')")
    @GetMapping("/snapshots")
    public ApiResponse<PageResponse<CompositeSnapshotListItemResponse>> listSnapshots(
            @RequestParam(required = false) String academicYear,
            @RequestParam(required = false) EducationLevel educationLevel,
            @RequestParam(required = false) String className,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ApiResponse.ok(compositeScoreService.listSnapshots(
                SecurityUtils.requireCurrentUser(), academicYear, educationLevel, className, page, size
        ));
    }

    @Operation(summary = "触发综测快照重算（本研强隔离并写入刷新日志）", description = "允许角色：ADMIN / TEACHER（辅导员仅可重算所辖班级）")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    @PostMapping("/snapshots/refresh")
    public ApiResponse<RefreshCompositeSnapshotResponse> refreshSnapshots(
            @Valid @RequestBody RefreshCompositeSnapshotRequest request
    ) {
        return ApiResponse.ok("综测快照重算完成", compositeScoreService.refreshSnapshots(
                SecurityUtils.requireCurrentUser(), request
        ));
    }

    @Operation(summary = "分页查询综测重算审计日志", description = "允许角色：ADMIN / TEACHER")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    @GetMapping("/refresh-logs")
    public ApiResponse<PageResponse<CompositeRefreshLogResponse>> listRefreshLogs(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ApiResponse.ok(compositeScoreService.listRefreshLogs(page, size));
    }
}
