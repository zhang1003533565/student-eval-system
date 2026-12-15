package com.studenteval.module.sys.controller;

import com.studenteval.common.dto.ApiResponse;
import com.studenteval.module.sys.dto.ChangePasswordRequest;
import com.studenteval.module.sys.dto.CurrentUserResponse;
import com.studenteval.module.sys.dto.LoginRequest;
import com.studenteval.module.sys.dto.LoginResponse;
import com.studenteval.module.sys.service.AuthService;
import com.studenteval.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Auth", description = "认证与账号安全接口")
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @Operation(summary = "账号密码登录", description = "公开接口（permitAll），返回 JWT 与用户信息")
    @PostMapping("/login")
    public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.ok(authService.login(request));
    }

    @Operation(summary = "获取当前登录用户信息", description = "允许角色：ADMIN / TEACHER / COMMITTEE / STUDENT")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER','COMMITTEE','STUDENT')")
    @GetMapping("/me")
    public ApiResponse<CurrentUserResponse> me() {
        return ApiResponse.ok(authService.getCurrentUser(SecurityUtils.requireCurrentUser()));
    }

    @Operation(summary = "修改当前用户密码", description = "允许角色：ADMIN / TEACHER / COMMITTEE / STUDENT")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER','COMMITTEE','STUDENT')")
    @PostMapping("/change-password")
    public ApiResponse<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        authService.changePassword(SecurityUtils.requireCurrentUser(), request);
        return ApiResponse.ok("密码修改成功", null);
    }
}
