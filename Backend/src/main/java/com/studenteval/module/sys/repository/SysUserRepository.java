package com.studenteval.module.sys.repository;

import com.studenteval.module.sys.entity.SysUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SysUserRepository extends JpaRepository<SysUser, Long> {
    Optional<SysUser> findByUsernameAndDeletedAtIsNull(String username);
    Optional<SysUser> findByIdAndDeletedAtIsNull(Long id);
    boolean existsByUsernameAndDeletedAtIsNull(String username);
    Page<SysUser> findByDeletedAtIsNull(Pageable pageable);
    Page<SysUser> findByRoleIdAndDeletedAtIsNull(Long roleId, Pageable pageable);
    List<SysUser> findByRoleIdAndDeletedAtIsNullOrderByIdAsc(Long roleId);
    List<SysUser> findByIdInAndDeletedAtIsNull(List<Long> ids);
}
