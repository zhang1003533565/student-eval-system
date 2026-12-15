package com.studenteval.module.score.controller;

import com.studenteval.common.dto.ApiResponse;
import com.studenteval.common.dto.PageResponse;
import com.studenteval.module.score.dto.ScoreAcademicYearListItemResponse;
import com.studenteval.module.score.dto.ScoreAcademicYearRequest;
import com.studenteval.module.score.dto.ScoreSubjectListItemResponse;
import com.studenteval.module.score.dto.ScoreSubjectRecordListItemResponse;
import com.studenteval.module.score.dto.ScoreSubjectRequest;
import com.studenteval.module.score.dto.UpsertScoreSubjectRecordRequest;
import com.studenteval.module.score.service.ScoreBaseService;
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

@Tag(name = "Score Base", description = "学年字典、科目主表与单科成绩管理接口")
@RestController
@RequestMapping("/api/score")
public class ScoreBaseController {

    private final ScoreBaseService scoreBaseService;

    public ScoreBaseController(ScoreBaseService scoreBaseService) {
        this.scoreBaseService = scoreBaseService;
    }

    @Operation(summary = "分页查询学年列表", description = "允许角色：ADMIN / TEACHER / COMMITTEE / STUDENT")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER','COMMITTEE','STUDENT')")
    @GetMapping("/academic-years")
    public ApiResponse<PageResponse<ScoreAcademicYearListItemResponse>> listAcademicYears(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ApiResponse.ok(scoreBaseService.listAcademicYears(page, size));
    }

    @Operation(summary = "新增学年", description = "允许角色：ADMIN")
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/academic-years")
    public ApiResponse<ScoreAcademicYearListItemResponse> createAcademicYear(
            @Valid @RequestBody ScoreAcademicYearRequest request
    ) {
        return ApiResponse.ok("学年创建成功", scoreBaseService.createAcademicYear(request));
    }

    @Operation(summary = "修改学年", description = "允许角色：ADMIN")
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/academic-years/{id}")
    public ApiResponse<ScoreAcademicYearListItemResponse> updateAcademicYear(
            @PathVariable Long id,
            @Valid @RequestBody ScoreAcademicYearRequest request
    ) {
        return ApiResponse.ok("学年更新成功", scoreBaseService.updateAcademicYear(id, request));
    }

    @Operation(summary = "设为当前学年", description = "允许角色：ADMIN")
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/academic-years/{id}/set-current")
    public ApiResponse<ScoreAcademicYearListItemResponse> setCurrentAcademicYear(@PathVariable Long id) {
        return ApiResponse.ok("已设为当前学年", scoreBaseService.setCurrentAcademicYear(id));
    }

    @Operation(summary = "软删除学年", description = "允许角色：ADMIN；当前学年禁止删除")
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/academic-years/{id}")
    public ApiResponse<Void> deleteAcademicYear(@PathVariable Long id) {
        scoreBaseService.deleteAcademicYear(id);
        return ApiResponse.ok("学年已删除", null);
    }

    @Operation(summary = "分页查询科目列表", description = "允许角色：ADMIN / TEACHER / COMMITTEE / STUDENT")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER','COMMITTEE','STUDENT')")
    @GetMapping("/subjects")
    public ApiResponse<PageResponse<ScoreSubjectListItemResponse>> listSubjects(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ApiResponse.ok(scoreBaseService.listSubjects(keyword, page, size));
    }

    @Operation(summary = "新增科目", description = "允许角色：ADMIN / TEACHER")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    @PostMapping("/subjects")
    public ApiResponse<ScoreSubjectListItemResponse> createSubject(@Valid @RequestBody ScoreSubjectRequest request) {
        return ApiResponse.ok("科目创建成功", scoreBaseService.createSubject(request));
    }

    @Operation(summary = "修改科目", description = "允许角色：ADMIN / TEACHER")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    @PutMapping("/subjects/{id}")
    public ApiResponse<ScoreSubjectListItemResponse> updateSubject(
            @PathVariable Long id,
            @Valid @RequestBody ScoreSubjectRequest request
    ) {
        return ApiResponse.ok("科目更新成功", scoreBaseService.updateSubject(id, request));
    }

    @Operation(summary = "软删除科目", description = "允许角色：ADMIN；已有关联成绩记录时禁止删除")
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/subjects/{id}")
    public ApiResponse<Void> deleteSubject(@PathVariable Long id) {
        scoreBaseService.deleteSubject(id);
        return ApiResponse.ok("科目已删除", null);
    }

    @Operation(summary = "分页查询单科成绩", description = "允许角色：ADMIN / TEACHER / COMMITTEE / STUDENT（四角色行级范围过滤）")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER','COMMITTEE','STUDENT')")
    @GetMapping("/subject-records")
    public ApiResponse<PageResponse<ScoreSubjectRecordListItemResponse>> listSubjectRecords(
            @RequestParam(required = false) Long studentId,
            @RequestParam(required = false) Long subjectId,
            @RequestParam(required = false) String semester,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ApiResponse.ok(scoreBaseService.listSubjectRecords(
                SecurityUtils.requireCurrentUser(), studentId, subjectId, semester, page, size
        ));
    }

    @Operation(summary = "录入或更新单科成绩", description = "允许角色：ADMIN / TEACHER（辅导员仅可操作所辖学生）")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    @PostMapping("/subject-records")
    public ApiResponse<ScoreSubjectRecordListItemResponse> upsertSubjectRecord(
            @Valid @RequestBody UpsertScoreSubjectRecordRequest request
    ) {
        return ApiResponse.ok("成绩保存成功", scoreBaseService.upsertSubjectRecord(SecurityUtils.requireCurrentUser(), request));
    }

    @Operation(summary = "软删除单科成绩", description = "允许角色：ADMIN / TEACHER（辅导员仅可操作所辖学生）")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    @DeleteMapping("/subject-records/{id}")
    public ApiResponse<Void> deleteSubjectRecord(@PathVariable Long id) {
        scoreBaseService.deleteSubjectRecord(SecurityUtils.requireCurrentUser(), id);
        return ApiResponse.ok("成绩记录已删除", null);
    }
}
