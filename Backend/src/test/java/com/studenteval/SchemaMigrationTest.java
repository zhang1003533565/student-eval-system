package com.studenteval;

import com.studenteval.module.sys.entity.SysRole;
import com.studenteval.module.sys.entity.SysUser;
import com.studenteval.module.sys.repository.SysRoleRepository;
import com.studenteval.module.sys.repository.SysUserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
class SchemaMigrationTest {

    private static final List<String> EXPECTED_TABLES = List.of(
            "sys_user", "sys_role",
            "org_college", "org_major", "org_grade", "org_class", "org_student",
            "score_academic_year", "score_subject", "score_subject_record",
            "score_moral_record", "score_intellectual_record", "score_physical_record",
            "score_import_batch", "score_import_item", "score_import_resource",
            "composite_weight", "composite_subject_config", "composite_physical_rule",
            "composite_second_class_rule", "composite_snapshot", "composite_refresh_log",
            "extra_template", "extra_template_group", "extra_template_item",
            "extra_template_level_rule", "extra_template_author_rule", "extra_teacher_template",
            "extra_submission_period", "extra_submission_window",
            "extra_application", "extra_application_event"
    );

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private SysRoleRepository sysRoleRepository;

    @Autowired
    private SysUserRepository sysUserRepository;

    @Test
    void shouldMigrateAll32TablesAndPassJpaSchemaValidation() {
        List<String> actualTables = jdbcTemplate.queryForList(
                "SELECT LOWER(TABLE_NAME) FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_SCHEMA = SCHEMA()",
                String.class
        );
        assertThat(actualTables).containsAll(EXPECTED_TABLES);
        assertThat(EXPECTED_TABLES).hasSize(32);
    }

    @Test
    void shouldSeedFourStandardRoles() {
        Set<String> roleNames = sysRoleRepository.findAll().stream()
                .map(SysRole::getName)
                .collect(Collectors.toSet());
        assertThat(roleNames).containsExactlyInAnyOrder("ADMIN", "TEACHER", "COMMITTEE", "STUDENT");
    }

    @Test
    void shouldEnforceUniqueUsernameConstraint() {
        SysRole adminRole = sysRoleRepository.findByNameAndDeletedAtIsNull("ADMIN").orElseThrow();

        SysUser user1 = new SysUser();
        user1.setUsername("unique_check_user");
        user1.setPassword("hashed_pw");
        user1.setRoleId(adminRole.getId());
        sysUserRepository.saveAndFlush(user1);

        SysUser user2 = new SysUser();
        user2.setUsername("unique_check_user");
        user2.setPassword("hashed_pw_2");
        user2.setRoleId(adminRole.getId());

        assertThatThrownBy(() -> sysUserRepository.saveAndFlush(user2))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
