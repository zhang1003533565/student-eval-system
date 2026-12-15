package com.studenteval.module.sys.controller;

import com.studenteval.common.dto.ApiResponse;
import com.studenteval.common.dto.PageResponse;
import com.studenteval.common.enums.RoleCode;
import com.studenteval.module.sys.dto.CreateSysUserRequest;
import com.studenteval.module.sys.dto.SysUserListItemResponse;
import com.studenteval.module.sys.dto.SysUserOptionResponse;
import com.studenteval.module.sys.service.SysUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "System Users", description = "系统账号管理接口")
@RestController
@RequestMapping("/api/sys/users")
public class SysUserController {

    private final SysUserService sysUserService;

    public SysUserController(SysUserService sysUserService) {
        this.sysUserService = sysUserService;
    }

    @Operation(summary = "分页查询系统用户", description = "允许角色：ADMIN")
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public ApiResponse<PageResponse<SysUserListItemResponse>> listUsers(
            @RequestParam(required = false) RoleCode role,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ApiResponse.ok(sysUserService.listUsers(role, page, size));
    }

    @Operation(summary = "按角色查询用户下拉选项（如辅导员/导师）", description = "允许角色：ADMIN / TEACHER")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    @GetMapping("/options")
    public ApiResponse<List<SysUserOptionResponse>> listUserOptions(
            @RequestParam(defaultValue = "TEACHER") RoleCode role
    ) {
        return ApiResponse.ok(sysUserService.listOptionsByRole(role));
    }

    @Operation(summary = "创建系统账号", description = "允许角色：ADMIN")
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ApiResponse<SysUserListItemResponse> createUser(@Valid @RequestBody CreateSysUserRequest request) {
        return ApiResponse.ok("账号创建成功", sysUserService.createUser(request));
    }
}
