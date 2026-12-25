package com.studenteval.module.org.controller;

import com.studenteval.common.dto.ApiResponse;
import com.studenteval.common.dto.PageResponse;
import com.studenteval.common.enums.EducationLevel;
import com.studenteval.module.org.dto.OrgClassListItemResponse;
import com.studenteval.module.org.dto.OrgClassRequest;
import com.studenteval.module.org.dto.OrgCollegeListItemResponse;
import com.studenteval.module.org.dto.OrgCollegeRequest;
import com.studenteval.module.org.dto.OrgGradeListItemResponse;
import com.studenteval.module.org.dto.OrgGradeRequest;
import com.studenteval.module.org.dto.OrgMajorListItemResponse;
import com.studenteval.module.org.dto.OrgMajorRequest;
import com.studenteval.module.org.service.OrgStructureService;
import com.studenteval.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Organization Structure", description = "组织架构管理接口（学院/专业/年级/班级）")
@RestController
@RequestMapping("/api/org")
public class OrgStructureController {

    private final OrgStructureService orgStructureService;

    public OrgStructureController(OrgStructureService orgStructureService) {
        this.orgStructureService = orgStructureService;
    }

    @Operation(summary = "分页查询学院列表", description = "允许角色：ADMIN / TEACHER / COMMITTEE / STUDENT")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER','COMMITTEE','STUDENT')")
    @GetMapping("/colleges")
    public ApiResponse<PageResponse<OrgCollegeListItemResponse>> listColleges(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ApiResponse.ok(orgStructureService.listColleges(keyword, page, size));
    }

    @Operation(summary = "新增学院", description = "允许角色：ADMIN")
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/colleges")
    public ApiResponse<OrgCollegeListItemResponse> createCollege(@Valid @RequestBody OrgCollegeRequest request) {
        return ApiResponse.ok("学院创建成功", orgStructureService.createCollege(request));
    }

    @Operation(summary = "修改学院", description = "允许角色：ADMIN")
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/colleges/{id}")
    public ApiResponse<OrgCollegeListItemResponse> updateCollege(
            @PathVariable Long id,
            @Valid @RequestBody OrgCollegeRequest request
    ) {
        return ApiResponse.ok("学院更新成功", orgStructureService.updateCollege(id, request));
    }

    @Operation(summary = "软删除学院", description = "允许角色：ADMIN；存在关联专业或班级时禁止删除")
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/colleges/{id}")
    public ApiResponse<Void> deleteCollege(@PathVariable Long id) {
        orgStructureService.deleteCollege(id);
        return ApiResponse.ok("学院已删除", null);
    }

    @Operation(summary = "分页查询专业列表", description = "允许角色：ADMIN / TEACHER / COMMITTEE / STUDENT")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER','COMMITTEE','STUDENT')")
    @GetMapping("/majors")
    public ApiResponse<PageResponse<OrgMajorListItemResponse>> listMajors(
            @RequestParam(required = false) Long collegeId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ApiResponse.ok(orgStructureService.listMajors(collegeId, page, size));
    }

    @Operation(summary = "新增专业", description = "允许角色：ADMIN")
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/majors")
    public ApiResponse<OrgMajorListItemResponse> createMajor(@Valid @RequestBody OrgMajorRequest request) {
        return ApiResponse.ok("专业创建成功", orgStructureService.createMajor(request));
    }

    @Operation(summary = "修改专业", description = "允许角色：ADMIN")
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/majors/{id}")
    public ApiResponse<OrgMajorListItemResponse> updateMajor(
            @PathVariable Long id,
            @Valid @RequestBody OrgMajorRequest request
    ) {
        return ApiResponse.ok("专业更新成功", orgStructureService.updateMajor(id, request));
    }

    @Operation(summary = "软删除专业", description = "允许角色：ADMIN；存在关联班级时禁止删除")
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/majors/{id}")
    public ApiResponse<Void> deleteMajor(@PathVariable Long id) {
        orgStructureService.deleteMajor(id);
        return ApiResponse.ok("专业已删除", null);
    }

    @Operation(summary = "分页查询年级列表", description = "允许角色：ADMIN / TEACHER / COMMITTEE / STUDENT")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER','COMMITTEE','STUDENT')")
    @GetMapping("/grades")
    public ApiResponse<PageResponse<OrgGradeListItemResponse>> listGrades(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ApiResponse.ok(orgStructureService.listGrades(page, size));
    }

    @Operation(summary = "新增年级", description = "允许角色：ADMIN")
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/grades")
    public ApiResponse<OrgGradeListItemResponse> createGrade(@Valid @RequestBody OrgGradeRequest request) {
        return ApiResponse.ok("年级创建成功", orgStructureService.createGrade(request));
    }

    @Operation(summary = "修改年级", description = "允许角色：ADMIN")
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/grades/{id}")
    public ApiResponse<OrgGradeListItemResponse> updateGrade(
            @PathVariable Long id,
            @Valid @RequestBody OrgGradeRequest request
    ) {
        return ApiResponse.ok("年级更新成功", orgStructureService.updateGrade(id, request));
    }

    @Operation(summary = "软删除年级", description = "允许角色：ADMIN；存在关联班级时禁止删除")
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/grades/{id}")
    public ApiResponse<Void> deleteGrade(@PathVariable Long id) {
        orgStructureService.deleteGrade(id);
        return ApiResponse.ok("年级已删除", null);
    }

    @Operation(summary = "分页查询班级列表", description = "允许角色：ADMIN / TEACHER / COMMITTEE（辅导员仅看所辖班级）")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER','COMMITTEE')")
    @GetMapping("/classes")
    public ApiResponse<PageResponse<OrgClassListItemResponse>> listClasses(
            @RequestParam(required = false) Long collegeId,
            @RequestParam(required = false) Long majorId,
            @RequestParam(required = false) String grade,
            @RequestParam(required = false) EducationLevel educationLevel,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ApiResponse.ok(orgStructureService.listClasses(
                SecurityUtils.requireCurrentUser(), collegeId, majorId, grade, educationLevel, keyword, page, size
        ));
    }

    @Operation(summary = "新增班级", description = "允许角色：TEACHER（自动绑定为当前登录辅导员本人）")
    @PreAuthorize("hasRole('TEACHER')")
    @PostMapping("/classes")
    public ApiResponse<OrgClassListItemResponse> createClass(@Valid @RequestBody OrgClassRequest request) {
        return ApiResponse.ok("班级创建成功", orgStructureService.createClass(SecurityUtils.requireCurrentUser(), request));
    }

    @Operation(summary = "修改班级", description = "允许角色：TEACHER（仅允许修改本人负责的班级）")
    @PreAuthorize("hasRole('TEACHER')")
    @PutMapping("/classes/{id}")
    public ApiResponse<OrgClassListItemResponse> updateClass(
            @PathVariable Long id,
            @Valid @RequestBody OrgClassRequest request
    ) {
        return ApiResponse.ok("班级更新成功", orgStructureService.updateClass(SecurityUtils.requireCurrentUser(), id, request));
    }

    @Operation(summary = "软删除班级", description = "允许角色：TEACHER（仅允许删除本人负责的班级；存在在籍学生时禁止删除）")
    @PreAuthorize("hasRole('TEACHER')")
    @DeleteMapping("/classes/{id}")
    public ApiResponse<Void> deleteClass(@PathVariable Long id) {
        orgStructureService.deleteClass(SecurityUtils.requireCurrentUser(), id);
        return ApiResponse.ok("班级已删除", null);
    }
}
