package com.studenteval.module.sys.service;

import com.studenteval.common.dto.PageResponse;
import com.studenteval.common.enums.RoleCode;
import com.studenteval.common.exception.BusinessException;
import com.studenteval.module.sys.dto.CreateSysUserRequest;
import com.studenteval.module.sys.dto.SysUserListItemResponse;
import com.studenteval.module.sys.dto.SysUserOptionResponse;
import com.studenteval.module.sys.entity.SysRole;
import com.studenteval.module.sys.entity.SysUser;
import com.studenteval.module.sys.repository.SysRoleRepository;
import com.studenteval.module.sys.repository.SysUserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class SysUserService {

    private final SysUserRepository sysUserRepository;
    private final SysRoleRepository sysRoleRepository;
    private final PasswordEncoder passwordEncoder;

    public SysUserService(
            SysUserRepository sysUserRepository,
            SysRoleRepository sysRoleRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.sysUserRepository = sysUserRepository;
        this.sysRoleRepository = sysRoleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public PageResponse<SysUserListItemResponse> listUsers(RoleCode roleFilter, int page, int size) {
        int safePage = Math.max(page, 1) - 1;
        int safeSize = Math.min(Math.max(size, 1), 100);
        PageRequest pageable = PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "id"));

        Map<Long, String> roleNameById = sysRoleRepository.findAll().stream()
                .collect(Collectors.toMap(SysRole::getId, SysRole::getName));

        Page<SysUser> userPage;
        if (roleFilter != null) {
            SysRole role = sysRoleRepository.findByNameAndDeletedAtIsNull(roleFilter.name())
                    .orElseThrow(() -> new BusinessException(400, HttpStatus.BAD_REQUEST, "角色不存在"));
            userPage = sysUserRepository.findByRoleIdAndDeletedAtIsNull(role.getId(), pageable);
        } else {
            userPage = sysUserRepository.findByDeletedAtIsNull(pageable);
        }

        Page<SysUserListItemResponse> dtoPage = userPage.map(u -> new SysUserListItemResponse(
                u.getId(),
                u.getUsername(),
                u.getNickname(),
                roleNameById.getOrDefault(u.getRoleId(), "UNKNOWN"),
                Boolean.TRUE.equals(u.getPasswordResetRequired()),
                u.getCreatedAt()
        ));
        return PageResponse.from(dtoPage);
    }

    @Transactional(readOnly = true)
    public List<SysUserOptionResponse> listOptionsByRole(RoleCode roleCode) {
        SysRole role = sysRoleRepository.findByNameAndDeletedAtIsNull(roleCode.name())
                .orElseThrow(() -> new BusinessException(400, HttpStatus.BAD_REQUEST, "角色不存在"));
        return sysUserRepository.findByRoleIdAndDeletedAtIsNullOrderByIdAsc(role.getId()).stream()
                .map(u -> new SysUserOptionResponse(u.getId(), u.getUsername(), u.getNickname(), role.getName()))
                .toList();
    }

    @Transactional
    public SysUserListItemResponse createUser(CreateSysUserRequest request) {
        String username = request.username().trim();
        if (sysUserRepository.existsByUsernameAndDeletedAtIsNull(username)) {
            throw new BusinessException(409, HttpStatus.CONFLICT, "用户名已存在: " + username);
        }
        SysRole role = sysRoleRepository.findByNameAndDeletedAtIsNull(request.role().name())
                .orElseThrow(() -> new BusinessException(400, HttpStatus.BAD_REQUEST, "角色不存在"));

        SysUser user = new SysUser();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setNickname(request.nickname().trim());
        user.setRoleId(role.getId());
        user.setPasswordResetRequired(Boolean.TRUE);
        SysUser saved = sysUserRepository.save(user);

        return new SysUserListItemResponse(
                saved.getId(),
                saved.getUsername(),
                saved.getNickname(),
                role.getName(),
                Boolean.TRUE.equals(saved.getPasswordResetRequired()),
                saved.getCreatedAt()
        );
    }
}
