package com.studenteval.module.extra.controller;

import com.studenteval.common.dto.ApiResponse;
import com.studenteval.common.dto.PageResponse;
import com.studenteval.common.enums.EducationLevel;
import com.studenteval.module.extra.dto.CreateExtraPeriodRequest;
import com.studenteval.module.extra.dto.CreateExtraTemplateItemRequest;
import com.studenteval.module.extra.dto.CreateExtraWindowRequest;
import com.studenteval.module.extra.dto.ExtraPeriodListItemResponse;
import com.studenteval.module.extra.dto.ExtraTemplateDetailResponse;
import com.studenteval.module.extra.dto.ExtraTemplateListItemResponse;
import com.studenteval.module.extra.dto.ExtraTemplateRequest;
import com.studenteval.module.extra.dto.ExtraWindowResponse;
import com.studenteval.module.extra.service.ExtraConfigService;
import com.studenteval.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Extra Templates & Windows", description = "加分模板树、申报周期与窗口期管理接口")
@RestController
@RequestMapping("/api/extra")
public class ExtraConfigController {

    private final ExtraConfigService extraConfigService;

    public ExtraConfigController(ExtraConfigService extraConfigService) {
        this.extraConfigService = extraConfigService;
    }

    @Operation(summary = "分页查询加分模板", description = "允许角色：ADMIN / TEACHER / COMMITTEE / STUDENT")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER','COMMITTEE','STUDENT')")
    @GetMapping("/templates")
    public ApiResponse<PageResponse<ExtraTemplateListItemResponse>> listTemplates(
            @RequestParam(required = false) EducationLevel educationLevel,
            @RequestParam(required = false) String scoreType,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ApiResponse.ok(extraConfigService.listTemplates(educationLevel, scoreType, page, size));
    }

    @Operation(summary = "查询加分模板树详情（含细项/级别/作者顺位）", description = "允许角色：ADMIN / TEACHER / COMMITTEE / STUDENT")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER','COMMITTEE','STUDENT')")
    @GetMapping("/templates/{id}")
    public ApiResponse<ExtraTemplateDetailResponse> getTemplateDetail(@PathVariable Long id) {
        return ApiResponse.ok(extraConfigService.getTemplateDetail(id));
    }

    @Operation(summary = "创建加分模板", description = "允许角色：ADMIN / TEACHER")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    @PostMapping("/templates")
    public ApiResponse<ExtraTemplateListItemResponse> createTemplate(@Valid @RequestBody ExtraTemplateRequest request) {
        return ApiResponse.ok("加分模板创建成功", extraConfigService.createTemplate(SecurityUtils.requireCurrentUser(), request));
    }

    @Operation(summary = "向模板添加细项及级别/作者规则", description = "允许角色：ADMIN / TEACHER")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    @PostMapping("/templates/{id}/items")
    public ApiResponse<ExtraTemplateDetailResponse.ItemNode> addTemplateItem(
            @PathVariable Long id,
            @Valid @RequestBody CreateExtraTemplateItemRequest request
    ) {
        return ApiResponse.ok("模板细项创建成功", extraConfigService.addTemplateItem(id, request));
    }

    @Operation(summary = "软删除加分模板", description = "允许角色：ADMIN；已有申报记录时禁止删除")
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/templates/{id}")
    public ApiResponse<Void> deleteTemplate(@PathVariable Long id) {
        extraConfigService.deleteTemplate(id);
        return ApiResponse.ok("加分模板已删除", null);
    }

    @Operation(summary = "分页查询申报周期", description = "允许角色：ADMIN / TEACHER / COMMITTEE / STUDENT")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER','COMMITTEE','STUDENT')")
    @GetMapping("/periods")
    public ApiResponse<PageResponse<ExtraPeriodListItemResponse>> listPeriods(
            @RequestParam(required = false) String academicYear,
            @RequestParam(required = false) EducationLevel educationLevel,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ApiResponse.ok(extraConfigService.listPeriods(
                SecurityUtils.requireCurrentUser(), academicYear, educationLevel, page, size
        ));
    }

    @Operation(summary = "创建申报周期", description = "允许角色：ADMIN / TEACHER")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    @PostMapping("/periods")
    public ApiResponse<ExtraPeriodListItemResponse> createPeriod(@Valid @RequestBody CreateExtraPeriodRequest request) {
        return ApiResponse.ok("申报周期创建成功", extraConfigService.createPeriod(SecurityUtils.requireCurrentUser(), request));
    }

    @Operation(summary = "查询指定周期的申报窗口", description = "允许角色：ADMIN / TEACHER / COMMITTEE / STUDENT")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER','COMMITTEE','STUDENT')")
    @GetMapping("/periods/{periodId}/windows")
    public ApiResponse<List<ExtraWindowResponse>> listWindows(@PathVariable Long periodId) {
        return ApiResponse.ok(extraConfigService.listWindows(periodId));
    }

    @Operation(summary = "创建班级申报窗口", description = "允许角色：ADMIN / TEACHER")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    @PostMapping("/windows")
    public ApiResponse<ExtraWindowResponse> createWindow(@Valid @RequestBody CreateExtraWindowRequest request) {
        return ApiResponse.ok("申报窗口创建成功", extraConfigService.createWindow(SecurityUtils.requireCurrentUser(), request));
    }

    @Operation(summary = "启停申报窗口", description = "允许角色：ADMIN / TEACHER")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    @PostMapping("/windows/{id}/toggle")
    public ApiResponse<ExtraWindowResponse> toggleWindow(
            @PathVariable Long id,
            @RequestParam boolean enabled
    ) {
        return ApiResponse.ok("窗口状态已更新", extraConfigService.toggleWindow(id, enabled));
    }
}
