package com.studenteval.module.sys.repository;

import com.studenteval.module.sys.entity.SysRole;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SysRoleRepository extends JpaRepository<SysRole, Long> {
    Optional<SysRole> findByNameAndDeletedAtIsNull(String name);
}
