package com.studenteval.module.sys.entity;

import com.studenteval.common.entity.BaseAuditEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "sys_user")
public class SysUser extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "username", nullable = false, unique = true, length = 64)
    private String username;

    @Column(name = "password", nullable = false, length = 255)
    private String password;

    @Column(name = "nickname", length = 64)
    private String nickname;

    @Column(name = "role_id", nullable = false)
    private Long roleId;

    @Column(name = "avatar_url", length = 512)
    private String avatarUrl;

    @Column(name = "password_reset_required", nullable = false)
    private Boolean passwordResetRequired = Boolean.TRUE;
}
