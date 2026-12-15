package com.studenteval.config;

import com.studenteval.module.sys.entity.SysRole;
import com.studenteval.module.sys.entity.SysUser;
import com.studenteval.module.sys.repository.SysRoleRepository;
import com.studenteval.module.sys.repository.SysUserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class DefaultAdminInitializer implements ApplicationRunner {

    private final SysUserRepository sysUserRepository;
    private final SysRoleRepository sysRoleRepository;
    private final PasswordEncoder passwordEncoder;
    private final String defaultAdminUsername;
    private final String defaultAdminPassword;

    public DefaultAdminInitializer(
            SysUserRepository sysUserRepository,
            SysRoleRepository sysRoleRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.init.admin-username:admin}") String defaultAdminUsername,
            @Value("${app.init.admin-password:Admin@123456}") String defaultAdminPassword
    ) {
        this.sysUserRepository = sysUserRepository;
        this.sysRoleRepository = sysRoleRepository;
        this.passwordEncoder = passwordEncoder;
        this.defaultAdminUsername = defaultAdminUsername;
        this.defaultAdminPassword = defaultAdminPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (sysUserRepository.count() > 0) {
            return;
        }
        SysRole adminRole = sysRoleRepository.findByNameAndDeletedAtIsNull("ADMIN").orElse(null);
        if (adminRole == null) {
            return;
        }
        SysUser admin = new SysUser();
        admin.setUsername(defaultAdminUsername);
        admin.setPassword(passwordEncoder.encode(defaultAdminPassword));
        admin.setNickname("系统管理员");
        admin.setRoleId(adminRole.getId());
        admin.setPasswordResetRequired(Boolean.TRUE);
        sysUserRepository.save(admin);
    }
}
