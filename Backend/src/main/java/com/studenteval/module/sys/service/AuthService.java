package com.studenteval.module.sys.service;

import com.studenteval.common.enums.RoleCode;
import com.studenteval.common.exception.BusinessException;
import com.studenteval.module.org.entity.OrgStudent;
import com.studenteval.module.org.repository.OrgStudentRepository;
import com.studenteval.module.sys.dto.ChangePasswordRequest;
import com.studenteval.module.sys.dto.CurrentUserResponse;
import com.studenteval.module.sys.dto.LoginRequest;
import com.studenteval.module.sys.dto.LoginResponse;
import com.studenteval.module.sys.entity.SysRole;
import com.studenteval.module.sys.entity.SysUser;
import com.studenteval.module.sys.repository.SysRoleRepository;
import com.studenteval.module.sys.repository.SysUserRepository;
import com.studenteval.security.AuthenticatedUser;
import com.studenteval.security.JwtTokenProvider;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final SysUserRepository sysUserRepository;
    private final SysRoleRepository sysRoleRepository;
    private final OrgStudentRepository orgStudentRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    public AuthService(
            SysUserRepository sysUserRepository,
            SysRoleRepository sysRoleRepository,
            OrgStudentRepository orgStudentRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenProvider jwtTokenProvider
    ) {
        this.sysUserRepository = sysUserRepository;
        this.sysRoleRepository = sysRoleRepository;
        this.orgStudentRepository = orgStudentRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        SysUser user = sysUserRepository.findByUsernameAndDeletedAtIsNull(request.username().trim())
                .orElseThrow(() -> new BusinessException(401, HttpStatus.UNAUTHORIZED, "用户名或密码错误"));

        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new BusinessException(401, HttpStatus.UNAUTHORIZED, "用户名或密码错误");
        }

        SysRole role = sysRoleRepository.findById(user.getRoleId())
                .orElseThrow(() -> new BusinessException(500, HttpStatus.INTERNAL_SERVER_ERROR, "用户角色配置异常"));
        RoleCode roleCode = RoleCode.valueOf(role.getName());
        Long studentId = orgStudentRepository.findByUserIdAndDeletedAtIsNull(user.getId())
                .map(OrgStudent::getId)
                .orElse(null);

        AuthenticatedUser principal = new AuthenticatedUser(
                user.getId(),
                user.getUsername(),
                user.getNickname(),
                roleCode,
                studentId
        );
        String token = jwtTokenProvider.generateToken(principal);
        return new LoginResponse(token, toCurrentUserResponse(user, roleCode, studentId));
    }

    @Transactional(readOnly = true)
    public CurrentUserResponse getCurrentUser(AuthenticatedUser currentUser) {
        SysUser user = sysUserRepository.findByIdAndDeletedAtIsNull(currentUser.userId())
                .orElseThrow(() -> new BusinessException(401, HttpStatus.UNAUTHORIZED, "账号不存在或已停用"));
        Long studentId = orgStudentRepository.findByUserIdAndDeletedAtIsNull(user.getId())
                .map(OrgStudent::getId)
                .orElse(null);
        return toCurrentUserResponse(user, currentUser.role(), studentId);
    }

    @Transactional
    public void changePassword(AuthenticatedUser currentUser, ChangePasswordRequest request) {
        SysUser user = sysUserRepository.findByIdAndDeletedAtIsNull(currentUser.userId())
                .orElseThrow(() -> new BusinessException(401, HttpStatus.UNAUTHORIZED, "账号不存在或已停用"));
        if (!passwordEncoder.matches(request.oldPassword(), user.getPassword())) {
            throw new BusinessException(400, HttpStatus.BAD_REQUEST, "原密码不正确");
        }
        user.setPassword(passwordEncoder.encode(request.newPassword()));
        user.setPasswordResetRequired(Boolean.FALSE);
        sysUserRepository.save(user);
    }

    private CurrentUserResponse toCurrentUserResponse(SysUser user, RoleCode roleCode, Long studentId) {
        return new CurrentUserResponse(
                user.getId(),
                user.getUsername(),
                user.getNickname(),
                roleCode.name(),
                user.getAvatarUrl(),
                Boolean.TRUE.equals(user.getPasswordResetRequired()),
                studentId
        );
    }
}
