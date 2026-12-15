package com.studenteval.module.extra.controller;

import com.studenteval.common.dto.ApiResponse;
import com.studenteval.common.dto.PageResponse;
import com.studenteval.module.extra.dto.CreateExtraApplicationRequest;
import com.studenteval.module.extra.dto.ExtraApplicationDetailResponse;
import com.studenteval.module.extra.dto.ExtraApplicationListItemResponse;
import com.studenteval.module.extra.dto.ReviewExtraApplicationRequest;
import com.studenteval.module.extra.service.ExtraApplicationService;
import com.studenteval.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Extra Applications", description = "加分申报、成果防重与不可变审批流接口")
@RestController
@RequestMapping("/api/extra/applications")
public class ExtraApplicationController {

    private final ExtraApplicationService applicationService;

    public ExtraApplicationController(ExtraApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @Operation(summary = "分页查询加分申报列表", description = "允许角色：ADMIN / TEACHER / COMMITTEE / STUDENT（四角色行级范围）")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER','COMMITTEE','STUDENT')")
    @GetMapping
    public ApiResponse<PageResponse<ExtraApplicationListItemResponse>> listApplications(
            @RequestParam(required = false) String academicYear,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String scoreType,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ApiResponse.ok(applicationService.listApplications(
                SecurityUtils.requireCurrentUser(), academicYear, status, scoreType, page, size
        ));
    }

    @Operation(summary = "查询申报详情与不可变审批事件流", description = "允许角色：ADMIN / TEACHER / COMMITTEE / STUDENT")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER','COMMITTEE','STUDENT')")
    @GetMapping("/{id}")
    public ApiResponse<ExtraApplicationDetailResponse> getApplicationDetail(@PathVariable Long id) {
        return ApiResponse.ok(applicationService.getApplicationDetail(SecurityUtils.requireCurrentUser(), id));
    }

    @Operation(summary = "学生提交加分申报", description = "允许角色：STUDENT / COMMITTEE；强校验窗口期、本研隔离与成果防重")
    @PreAuthorize("hasAnyRole('STUDENT','COMMITTEE')")
    @PostMapping
    public ApiResponse<ExtraApplicationDetailResponse> submitApplication(
            @Valid @RequestBody CreateExtraApplicationRequest request
    ) {
        return ApiResponse.ok("加分申报提交成功", applicationService.submitApplication(SecurityUtils.requireCurrentUser(), request));
    }

    @Operation(summary = "学生修改并重新提交被退回的申报", description = "允许角色：STUDENT / COMMITTEE；递增版本号并追加不可变事件")
    @PreAuthorize("hasAnyRole('STUDENT','COMMITTEE')")
    @PutMapping("/{id}/resubmit")
    public ApiResponse<ExtraApplicationDetailResponse> resubmitApplication(
            @PathVariable Long id,
            @Valid @RequestBody CreateExtraApplicationRequest request
    ) {
        return ApiResponse.ok("申报已重新提交", applicationService.resubmitApplication(SecurityUtils.requireCurrentUser(), id, request));
    }

    @Operation(summary = "审批申报（班委初审 / 教师终审）", description = "允许角色：COMMITTEE（仅本班初审）/ TEACHER（所辖终审）/ ADMIN")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER','COMMITTEE')")
    @PostMapping("/{id}/review")
    public ApiResponse<ExtraApplicationDetailResponse> reviewApplication(
            @PathVariable Long id,
            @Valid @RequestBody ReviewExtraApplicationRequest request
    ) {
        return ApiResponse.ok("审批操作成功", applicationService.reviewApplication(SecurityUtils.requireCurrentUser(), id, request));
    }

    @Operation(summary = "学生撤回加分申报", description = "允许角色：STUDENT / COMMITTEE；校验窗口期并追加不可变事件")
    @PreAuthorize("hasAnyRole('STUDENT','COMMITTEE')")
    @PostMapping("/{id}/withdraw")
    public ApiResponse<ExtraApplicationDetailResponse> withdrawApplication(
            @PathVariable Long id,
            @RequestParam(required = false) String reason
    ) {
        return ApiResponse.ok("撤回操作已处理", applicationService.withdrawApplication(SecurityUtils.requireCurrentUser(), id, reason));
    }
}
