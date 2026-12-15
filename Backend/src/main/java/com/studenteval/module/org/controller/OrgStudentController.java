package com.studenteval.module.org.controller;

import com.studenteval.common.dto.ApiResponse;
import com.studenteval.common.dto.PageResponse;
import com.studenteval.common.enums.EducationLevel;
import com.studenteval.module.org.dto.CreateOrgStudentRequest;
import com.studenteval.module.org.dto.OrgStudentDetailResponse;
import com.studenteval.module.org.dto.OrgStudentListItemResponse;
import com.studenteval.module.org.dto.UpdateOrgStudentRequest;
import com.studenteval.module.org.service.OrgStudentService;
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

@Tag(name = "Organization Students", description = "学生学籍管理接口（支持本/硕/博及研究生导师）")
@RestController
@RequestMapping("/api/org/students")
public class OrgStudentController {

    private final OrgStudentService orgStudentService;

    public OrgStudentController(OrgStudentService orgStudentService) {
        this.orgStudentService = orgStudentService;
    }

    @Operation(summary = "分页查询学生学籍列表", description = "允许角色：ADMIN / TEACHER / COMMITTEE / STUDENT（按四角色行级范围过滤）")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER','COMMITTEE','STUDENT')")
    @GetMapping
    public ApiResponse<PageResponse<OrgStudentListItemResponse>> listStudents(
            @RequestParam(required = false) Long classId,
            @RequestParam(required = false) EducationLevel educationLevel,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ApiResponse.ok(orgStudentService.listStudents(
                SecurityUtils.requireCurrentUser(), classId, educationLevel, keyword, page, size
        ));
    }

    @Operation(summary = "查询学生学籍详情", description = "允许角色：ADMIN / TEACHER / COMMITTEE / STUDENT（强制校验本人/本班/所辖/指导范围）")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER','COMMITTEE','STUDENT')")
    @GetMapping("/{id}")
    public ApiResponse<OrgStudentDetailResponse> getStudentDetail(@PathVariable Long id) {
        return ApiResponse.ok(orgStudentService.getStudentDetail(SecurityUtils.requireCurrentUser(), id));
    }

    @Operation(summary = "新增学生学籍并同步创建登录账号", description = "允许角色：ADMIN / TEACHER（辅导员仅可操作所辖班级）")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    @PostMapping
    public ApiResponse<OrgStudentListItemResponse> createStudent(@Valid @RequestBody CreateOrgStudentRequest request) {
        return ApiResponse.ok("学生档案创建成功", orgStudentService.createStudent(SecurityUtils.requireCurrentUser(), request));
    }

    @Operation(summary = "更新学生学籍信息", description = "允许角色：ADMIN / TEACHER（辅导员仅可修改所辖学生及目标班级）")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    @PutMapping("/{id}")
    public ApiResponse<OrgStudentListItemResponse> updateStudent(
            @PathVariable Long id,
            @Valid @RequestBody UpdateOrgStudentRequest request
    ) {
        return ApiResponse.ok("学生档案更新成功", orgStudentService.updateStudent(SecurityUtils.requireCurrentUser(), id, request));
    }

    @Operation(summary = "软删除学生学籍", description = "允许角色：ADMIN / TEACHER（已有成绩或申报记录时禁止删除）")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    @DeleteMapping("/{id}")
    public ApiResponse<Void> deleteStudent(@PathVariable Long id) {
        orgStudentService.deleteStudent(SecurityUtils.requireCurrentUser(), id);
        return ApiResponse.ok("学生档案已删除", null);
    }
}
