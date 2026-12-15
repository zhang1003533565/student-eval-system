-- ============================================================================
-- Student Eval System V2 Baseline Schema (32 Core Tables)
-- Conventions:
--   - Table prefix: sys_, org_, score_, composite_, extra_ (singular snake_case)
--   - All 32 tables include created_at, updated_at, deleted_at (soft delete)
--   - Built-in undergraduate / master / PhD isolation via education_level
-- ============================================================================

-- ============================================================================
-- Module 01: System Auth & Organization (7 tables)
-- ============================================================================

CREATE TABLE sys_role (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    name VARCHAR(32) NOT NULL,
    description VARCHAR(255) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    deleted_at DATETIME(3) NULL DEFAULT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_sys_role_name UNIQUE (name)
);

CREATE TABLE sys_user (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    username VARCHAR(64) NOT NULL,
    password VARCHAR(255) NOT NULL,
    nickname VARCHAR(64) NULL,
    role_id BIGINT UNSIGNED NOT NULL,
    avatar_url VARCHAR(512) NULL,
    password_reset_required BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    deleted_at DATETIME(3) NULL DEFAULT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_sys_user_username UNIQUE (username),
    CONSTRAINT fk_sys_user_sys_role FOREIGN KEY (role_id) REFERENCES sys_role (id)
);
CREATE INDEX idx_sys_user_role_id ON sys_user (role_id);

CREATE TABLE org_college (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    name VARCHAR(128) NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    deleted_at DATETIME(3) NULL DEFAULT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_org_college_name UNIQUE (name)
);

CREATE TABLE org_major (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    college_id BIGINT UNSIGNED NOT NULL,
    name VARCHAR(128) NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    deleted_at DATETIME(3) NULL DEFAULT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_org_major_college_name UNIQUE (college_id, name),
    CONSTRAINT fk_org_major_org_college FOREIGN KEY (college_id) REFERENCES org_college (id)
);
CREATE INDEX idx_org_major_college_id ON org_major (college_id);

CREATE TABLE org_grade (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    name VARCHAR(32) NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    deleted_at DATETIME(3) NULL DEFAULT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_org_grade_name UNIQUE (name)
);

CREATE TABLE org_class (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    college_id BIGINT UNSIGNED NOT NULL,
    major_id BIGINT UNSIGNED NOT NULL,
    teacher_id BIGINT UNSIGNED NULL,
    name VARCHAR(128) NOT NULL,
    grade VARCHAR(32) NOT NULL,
    education_level VARCHAR(20) NOT NULL DEFAULT 'UNDERGRAD',
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    deleted_at DATETIME(3) NULL DEFAULT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_org_class_name_grade UNIQUE (name, grade),
    CONSTRAINT fk_org_class_org_college FOREIGN KEY (college_id) REFERENCES org_college (id),
    CONSTRAINT fk_org_class_org_major FOREIGN KEY (major_id) REFERENCES org_major (id),
    CONSTRAINT fk_org_class_teacher FOREIGN KEY (teacher_id) REFERENCES sys_user (id),
    CONSTRAINT chk_org_class_education_level CHECK (education_level IN ('UNDERGRAD', 'MASTER', 'PHD'))
);
CREATE INDEX idx_org_class_teacher_id ON org_class (teacher_id);
CREATE INDEX idx_org_class_major_grade ON org_class (major_id, grade);

CREATE TABLE org_student (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    user_id BIGINT UNSIGNED NOT NULL,
    student_no VARCHAR(64) NOT NULL,
    name VARCHAR(64) NOT NULL,
    class_id BIGINT UNSIGNED NOT NULL,
    teacher_id BIGINT UNSIGNED NULL,
    advisor_id BIGINT UNSIGNED NULL,
    education_level VARCHAR(20) NOT NULL DEFAULT 'UNDERGRAD',
    phone VARCHAR(30) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    deleted_at DATETIME(3) NULL DEFAULT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_org_student_user_id UNIQUE (user_id),
    CONSTRAINT uk_org_student_student_no UNIQUE (student_no),
    CONSTRAINT fk_org_student_user FOREIGN KEY (user_id) REFERENCES sys_user (id),
    CONSTRAINT fk_org_student_org_class FOREIGN KEY (class_id) REFERENCES org_class (id),
    CONSTRAINT fk_org_student_teacher FOREIGN KEY (teacher_id) REFERENCES sys_user (id),
    CONSTRAINT fk_org_student_advisor FOREIGN KEY (advisor_id) REFERENCES sys_user (id),
    CONSTRAINT chk_org_student_education_level CHECK (education_level IN ('UNDERGRAD', 'MASTER', 'PHD'))
);
CREATE INDEX idx_org_student_class_id ON org_student (class_id);
CREATE INDEX idx_org_student_teacher_id ON org_student (teacher_id);
CREATE INDEX idx_org_student_advisor_id ON org_student (advisor_id);

-- ============================================================================
-- Module 02: Academic Year, Subjects & Score Import (9 tables)
-- ============================================================================

CREATE TABLE score_academic_year (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    name VARCHAR(32) NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    is_current BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    deleted_at DATETIME(3) NULL DEFAULT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_score_academic_year_name UNIQUE (name)
);

CREATE TABLE score_subject (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    subject_name VARCHAR(128) NOT NULL,
    category VARCHAR(64) NOT NULL DEFAULT 'REQUIRED',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    deleted_at DATETIME(3) NULL DEFAULT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_score_subject_name UNIQUE (subject_name)
);

CREATE TABLE score_subject_record (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    student_id BIGINT UNSIGNED NOT NULL,
    subject_id BIGINT UNSIGNED NOT NULL,
    semester VARCHAR(32) NOT NULL,
    score DECIMAL(8, 2) NOT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    deleted_at DATETIME(3) NULL DEFAULT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_score_subject_record_stu_sub_sem UNIQUE (student_id, subject_id, semester),
    CONSTRAINT fk_score_subject_record_student FOREIGN KEY (student_id) REFERENCES org_student (id),
    CONSTRAINT fk_score_subject_record_subject FOREIGN KEY (subject_id) REFERENCES score_subject (id)
);
CREATE INDEX idx_score_subject_record_semester ON score_subject_record (semester);

CREATE TABLE score_moral_record (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    student_id BIGINT UNSIGNED NOT NULL,
    academic_year VARCHAR(32) NOT NULL,
    semester VARCHAR(32) NULL,
    activity_score DECIMAL(8, 2) NOT NULL DEFAULT 0.00,
    second_class_score DECIMAL(8, 2) NOT NULL DEFAULT 0.00,
    bonus_score DECIMAL(8, 2) NOT NULL DEFAULT 0.00,
    total_score DECIMAL(8, 2) NOT NULL DEFAULT 0.00,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    deleted_at DATETIME(3) NULL DEFAULT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_score_moral_record_stu_year UNIQUE (student_id, academic_year),
    CONSTRAINT fk_score_moral_record_student FOREIGN KEY (student_id) REFERENCES org_student (id)
);
CREATE INDEX idx_score_moral_record_year ON score_moral_record (academic_year);

CREATE TABLE score_intellectual_record (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    student_id BIGINT UNSIGNED NOT NULL,
    academic_year VARCHAR(32) NOT NULL,
    semester VARCHAR(32) NULL,
    course_score DECIMAL(8, 2) NOT NULL DEFAULT 0.00,
    bonus_score DECIMAL(8, 2) NOT NULL DEFAULT 0.00,
    total_score DECIMAL(8, 2) NOT NULL DEFAULT 0.00,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    deleted_at DATETIME(3) NULL DEFAULT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_score_intellectual_record_stu_year UNIQUE (student_id, academic_year),
    CONSTRAINT fk_score_intellectual_record_student FOREIGN KEY (student_id) REFERENCES org_student (id)
);
CREATE INDEX idx_score_intellectual_record_year ON score_intellectual_record (academic_year);

CREATE TABLE score_physical_record (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    student_id BIGINT UNSIGNED NOT NULL,
    academic_year VARCHAR(32) NOT NULL,
    semester VARCHAR(32) NULL,
    raw_score DECIMAL(8, 2) NOT NULL DEFAULT 0.00,
    percentage DECIMAL(6, 4) NOT NULL DEFAULT 1.0000,
    bonus_score DECIMAL(8, 2) NOT NULL DEFAULT 0.00,
    total_score DECIMAL(8, 2) NOT NULL DEFAULT 0.00,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    deleted_at DATETIME(3) NULL DEFAULT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_score_physical_record_stu_year UNIQUE (student_id, academic_year),
    CONSTRAINT fk_score_physical_record_student FOREIGN KEY (student_id) REFERENCES org_student (id)
);
CREATE INDEX idx_score_physical_record_year ON score_physical_record (academic_year);

CREATE TABLE score_import_batch (
    id VARCHAR(64) NOT NULL,
    semester VARCHAR(32) NOT NULL,
    class_name VARCHAR(128) NULL,
    created_score_count INT NOT NULL DEFAULT 0,
    updated_score_count INT NOT NULL DEFAULT 0,
    unchanged_score_count INT NOT NULL DEFAULT 0,
    error_count INT NOT NULL DEFAULT 0,
    undone BOOLEAN NOT NULL DEFAULT FALSE,
    created_by_user_id BIGINT UNSIGNED NOT NULL,
    created_by_name VARCHAR(64) NULL,
    created_by_role VARCHAR(32) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    deleted_at DATETIME(3) NULL DEFAULT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_score_import_batch_user FOREIGN KEY (created_by_user_id) REFERENCES sys_user (id)
);
CREATE INDEX idx_score_import_batch_semester ON score_import_batch (semester);
CREATE INDEX idx_score_import_batch_created_by ON score_import_batch (created_by_user_id);

CREATE TABLE score_import_item (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    batch_id VARCHAR(64) NOT NULL,
    score_id BIGINT UNSIGNED NULL,
    action_type VARCHAR(32) NOT NULL,
    previous_score DECIMAL(8, 2) NULL,
    current_score DECIMAL(8, 2) NULL,
    student_id BIGINT UNSIGNED NOT NULL,
    subject_id BIGINT UNSIGNED NOT NULL,
    semester VARCHAR(32) NOT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    deleted_at DATETIME(3) NULL DEFAULT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_score_import_item_batch FOREIGN KEY (batch_id) REFERENCES score_import_batch (id),
    CONSTRAINT fk_score_import_item_student FOREIGN KEY (student_id) REFERENCES org_student (id),
    CONSTRAINT fk_score_import_item_subject FOREIGN KEY (subject_id) REFERENCES score_subject (id)
);
CREATE INDEX idx_score_import_item_batch_id ON score_import_item (batch_id);

CREATE TABLE score_import_resource (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    batch_id VARCHAR(64) NOT NULL,
    resource_type VARCHAR(32) NOT NULL,
    resource_id BIGINT UNSIGNED NOT NULL,
    resource_name VARCHAR(128) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    deleted_at DATETIME(3) NULL DEFAULT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_score_import_resource_batch FOREIGN KEY (batch_id) REFERENCES score_import_batch (id)
);
CREATE INDEX idx_score_import_resource_batch_id ON score_import_resource (batch_id);

-- ============================================================================
-- Module 03: Composite Evaluation Rules & Snapshots (6 tables)
-- ============================================================================

CREATE TABLE composite_weight (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    education_level VARCHAR(20) NOT NULL DEFAULT 'UNDERGRAD',
    moral_base_weight DECIMAL(6, 4) NOT NULL DEFAULT 0.1500,
    moral_extra_weight DECIMAL(6, 4) NOT NULL DEFAULT 0.0500,
    intellectual_base_weight DECIMAL(6, 4) NOT NULL DEFAULT 0.6000,
    intellectual_extra_weight DECIMAL(6, 4) NOT NULL DEFAULT 0.1000,
    physical_base_weight DECIMAL(6, 4) NOT NULL DEFAULT 0.0800,
    physical_extra_weight DECIMAL(6, 4) NOT NULL DEFAULT 0.0200,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    deleted_at DATETIME(3) NULL DEFAULT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_composite_weight_edu_level UNIQUE (education_level),
    CONSTRAINT chk_composite_weight_edu_level CHECK (education_level IN ('UNDERGRAD', 'MASTER', 'PHD'))
);

CREATE TABLE composite_subject_config (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    academic_year VARCHAR(32) NOT NULL,
    major_id BIGINT UNSIGNED NULL,
    grade VARCHAR(32) NULL,
    class_name VARCHAR(128) NULL,
    subject_id BIGINT UNSIGNED NOT NULL,
    composite_category VARCHAR(32) NOT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    deleted_at DATETIME(3) NULL DEFAULT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_composite_subject_config_major FOREIGN KEY (major_id) REFERENCES org_major (id),
    CONSTRAINT fk_composite_subject_config_subject FOREIGN KEY (subject_id) REFERENCES score_subject (id)
);
CREATE INDEX idx_composite_subject_config_year ON composite_subject_config (academic_year);

CREATE TABLE composite_physical_rule (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    academic_year VARCHAR(32) NOT NULL,
    class_name VARCHAR(128) NOT NULL,
    full_score_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    updated_by_user_id BIGINT UNSIGNED NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    deleted_at DATETIME(3) NULL DEFAULT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_composite_physical_rule_year_class UNIQUE (academic_year, class_name),
    CONSTRAINT fk_composite_physical_rule_user FOREIGN KEY (updated_by_user_id) REFERENCES sys_user (id)
);

CREATE TABLE composite_second_class_rule (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    label VARCHAR(64) NOT NULL,
    min_score DECIMAL(8, 2) NOT NULL,
    max_score DECIMAL(8, 2) NOT NULL,
    moral_score DECIMAL(8, 2) NOT NULL,
    sort_order INT NOT NULL DEFAULT 0,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    deleted_at DATETIME(3) NULL DEFAULT NULL,
    PRIMARY KEY (id)
);

CREATE TABLE composite_snapshot (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    academic_year VARCHAR(32) NOT NULL,
    scope_type VARCHAR(32) NOT NULL,
    scope_owner_id BIGINT UNSIGNED NULL,
    class_name VARCHAR(128) NULL,
    student_id BIGINT UNSIGNED NOT NULL,
    major_id BIGINT UNSIGNED NULL,
    grade VARCHAR(32) NULL,
    rank_no INT NULL,
    moral_base_score DECIMAL(8, 2) NOT NULL DEFAULT 0.00,
    moral_extra_score DECIMAL(8, 2) NOT NULL DEFAULT 0.00,
    intellectual_base_score DECIMAL(8, 2) NOT NULL DEFAULT 0.00,
    intellectual_extra_score DECIMAL(8, 2) NOT NULL DEFAULT 0.00,
    physical_base_score DECIMAL(8, 2) NOT NULL DEFAULT 0.00,
    physical_extra_score DECIMAL(8, 2) NOT NULL DEFAULT 0.00,
    weighted_moral_base_score DECIMAL(8, 4) NOT NULL DEFAULT 0.0000,
    weighted_moral_extra_score DECIMAL(8, 4) NOT NULL DEFAULT 0.0000,
    weighted_intellectual_base_score DECIMAL(8, 4) NOT NULL DEFAULT 0.0000,
    weighted_intellectual_extra_score DECIMAL(8, 4) NOT NULL DEFAULT 0.0000,
    weighted_physical_base_score DECIMAL(8, 4) NOT NULL DEFAULT 0.0000,
    weighted_physical_extra_score DECIMAL(8, 4) NOT NULL DEFAULT 0.0000,
    total_score DECIMAL(8, 4) NOT NULL DEFAULT 0.0000,
    dimension_scores_json TEXT NULL,
    updated_by_user_id BIGINT UNSIGNED NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    deleted_at DATETIME(3) NULL DEFAULT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_composite_snapshot_year_scope_stu UNIQUE (academic_year, scope_type, student_id),
    CONSTRAINT fk_composite_snapshot_student FOREIGN KEY (student_id) REFERENCES org_student (id),
    CONSTRAINT fk_composite_snapshot_major FOREIGN KEY (major_id) REFERENCES org_major (id),
    CONSTRAINT fk_composite_snapshot_scope_owner FOREIGN KEY (scope_owner_id) REFERENCES sys_user (id),
    CONSTRAINT fk_composite_snapshot_updated_by FOREIGN KEY (updated_by_user_id) REFERENCES sys_user (id)
);
CREATE INDEX idx_composite_snapshot_year_class ON composite_snapshot (academic_year, class_name);

CREATE TABLE composite_refresh_log (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    academic_year VARCHAR(32) NOT NULL,
    scope_type VARCHAR(32) NOT NULL,
    scope_owner_id BIGINT UNSIGNED NULL,
    updated_by_user_id BIGINT UNSIGNED NOT NULL,
    updated_by_name VARCHAR(64) NULL,
    updated_by_role VARCHAR(32) NULL,
    refresh_count INT NOT NULL DEFAULT 0,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    deleted_at DATETIME(3) NULL DEFAULT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_composite_refresh_log_scope_owner FOREIGN KEY (scope_owner_id) REFERENCES sys_user (id),
    CONSTRAINT fk_composite_refresh_log_updated_by FOREIGN KEY (updated_by_user_id) REFERENCES sys_user (id)
);
CREATE INDEX idx_composite_refresh_log_year ON composite_refresh_log (academic_year);

-- ============================================================================
-- Module 04: Extra Score Templates & Approval Workflow (10 tables)
-- ============================================================================

CREATE TABLE extra_template (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    education_level VARCHAR(20) NOT NULL DEFAULT 'UNDERGRAD',
    name VARCHAR(128) NOT NULL,
    score_type VARCHAR(32) NOT NULL,
    max_score DECIMAL(8, 2) NULL,
    description TEXT NULL,
    proof_requirement TEXT NULL,
    creator_id BIGINT UNSIGNED NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    deleted_at DATETIME(3) NULL DEFAULT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_extra_template_creator FOREIGN KEY (creator_id) REFERENCES sys_user (id),
    CONSTRAINT chk_extra_template_edu_level CHECK (education_level IN ('UNDERGRAD', 'MASTER', 'PHD'))
);
CREATE INDEX idx_extra_template_edu_type ON extra_template (education_level, score_type);

CREATE TABLE extra_template_group (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    template_id BIGINT UNSIGNED NOT NULL,
    group_name VARCHAR(128) NOT NULL,
    max_score DECIMAL(8, 2) NULL,
    same_event_best_only BOOLEAN NOT NULL DEFAULT FALSE,
    sort_order INT NOT NULL DEFAULT 0,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    deleted_at DATETIME(3) NULL DEFAULT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_extra_template_group_template FOREIGN KEY (template_id) REFERENCES extra_template (id)
);
CREATE INDEX idx_extra_template_group_tpl_id ON extra_template_group (template_id);

CREATE TABLE extra_template_item (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    template_id BIGINT UNSIGNED NOT NULL,
    group_id BIGINT UNSIGNED NULL,
    item_name VARCHAR(128) NOT NULL,
    description TEXT NULL,
    max_authors INT NULL,
    same_event_max_count INT NULL,
    score_direction VARCHAR(16) NOT NULL DEFAULT 'ADD',
    sort_order INT NOT NULL DEFAULT 0,
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    deleted_at DATETIME(3) NULL DEFAULT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_extra_template_item_template FOREIGN KEY (template_id) REFERENCES extra_template (id),
    CONSTRAINT fk_extra_template_item_group FOREIGN KEY (group_id) REFERENCES extra_template_group (id)
);
CREATE INDEX idx_extra_template_item_tpl_id ON extra_template_item (template_id);

CREATE TABLE extra_template_level_rule (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    item_id BIGINT UNSIGNED NOT NULL,
    level_name VARCHAR(128) NOT NULL,
    score DECIMAL(8, 2) NOT NULL,
    sort_order INT NOT NULL DEFAULT 0,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    deleted_at DATETIME(3) NULL DEFAULT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_extra_tpl_level_rule_item FOREIGN KEY (item_id) REFERENCES extra_template_item (id)
);
CREATE INDEX idx_extra_tpl_level_rule_item_id ON extra_template_level_rule (item_id);

CREATE TABLE extra_template_author_rule (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    item_id BIGINT UNSIGNED NOT NULL,
    level_rule_id BIGINT UNSIGNED NULL,
    author_label VARCHAR(64) NOT NULL,
    mode VARCHAR(32) NOT NULL DEFAULT 'RATIO',
    ratio DECIMAL(6, 4) NULL,
    fixed_score DECIMAL(8, 2) NULL,
    sort_order INT NOT NULL DEFAULT 0,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    deleted_at DATETIME(3) NULL DEFAULT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_extra_tpl_author_rule_item FOREIGN KEY (item_id) REFERENCES extra_template_item (id),
    CONSTRAINT fk_extra_tpl_author_rule_level FOREIGN KEY (level_rule_id) REFERENCES extra_template_level_rule (id)
);
CREATE INDEX idx_extra_tpl_author_rule_item_id ON extra_template_author_rule (item_id);

CREATE TABLE extra_teacher_template (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    teacher_id BIGINT UNSIGNED NOT NULL,
    score_type VARCHAR(32) NOT NULL,
    template_id BIGINT UNSIGNED NOT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    deleted_at DATETIME(3) NULL DEFAULT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_extra_teacher_tpl_teacher_type UNIQUE (teacher_id, score_type),
    CONSTRAINT fk_extra_teacher_tpl_teacher FOREIGN KEY (teacher_id) REFERENCES sys_user (id),
    CONSTRAINT fk_extra_teacher_tpl_template FOREIGN KEY (template_id) REFERENCES extra_template (id)
);

CREATE TABLE extra_submission_period (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    batch_code VARCHAR(64) NOT NULL,
    academic_year VARCHAR(32) NOT NULL,
    education_level VARCHAR(20) NOT NULL DEFAULT 'UNDERGRAD',
    teacher_id BIGINT UNSIGNED NOT NULL,
    period_type VARCHAR(32) NOT NULL DEFAULT 'REGULAR',
    period_no INT NOT NULL DEFAULT 1,
    display_name VARCHAR(128) NOT NULL,
    start_time DATETIME(3) NOT NULL,
    end_time DATETIME(3) NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'OPEN',
    settled_at DATETIME(3) NULL,
    created_by BIGINT UNSIGNED NOT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    deleted_at DATETIME(3) NULL DEFAULT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_extra_submission_period_code UNIQUE (batch_code),
    CONSTRAINT fk_extra_sub_period_teacher FOREIGN KEY (teacher_id) REFERENCES sys_user (id),
    CONSTRAINT fk_extra_sub_period_creator FOREIGN KEY (created_by) REFERENCES sys_user (id),
    CONSTRAINT chk_extra_sub_period_edu_level CHECK (education_level IN ('UNDERGRAD', 'MASTER', 'PHD'))
);
CREATE INDEX idx_extra_sub_period_year_edu ON extra_submission_period (academic_year, education_level);

CREATE TABLE extra_submission_window (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    period_id BIGINT UNSIGNED NOT NULL,
    class_name VARCHAR(128) NOT NULL,
    teacher_id BIGINT UNSIGNED NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    start_time DATETIME(3) NOT NULL,
    end_time DATETIME(3) NOT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    deleted_at DATETIME(3) NULL DEFAULT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_extra_sub_window_period_class UNIQUE (period_id, class_name),
    CONSTRAINT fk_extra_sub_window_period FOREIGN KEY (period_id) REFERENCES extra_submission_period (id),
    CONSTRAINT fk_extra_sub_window_teacher FOREIGN KEY (teacher_id) REFERENCES sys_user (id)
);

CREATE TABLE extra_application (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    student_id BIGINT UNSIGNED NOT NULL,
    teacher_id BIGINT UNSIGNED NOT NULL,
    academic_year VARCHAR(32) NOT NULL,
    submission_period_id BIGINT UNSIGNED NOT NULL,
    submission_window_id BIGINT UNSIGNED NOT NULL,
    score_type VARCHAR(32) NOT NULL,
    template_id BIGINT UNSIGNED NOT NULL,
    item_id BIGINT UNSIGNED NOT NULL,
    level_rule_id BIGINT UNSIGNED NULL,
    author_rule_id BIGINT UNSIGNED NULL,
    score_direction VARCHAR(16) NOT NULL DEFAULT 'ADD',
    base_score DECIMAL(8, 2) NOT NULL DEFAULT 0.00,
    author_ratio DECIMAL(6, 4) NOT NULL DEFAULT 1.0000,
    expected_score DECIMAL(8, 2) NOT NULL DEFAULT 0.00,
    cert_name VARCHAR(255) NOT NULL,
    achievement_code VARCHAR(128) NULL,
    detail_desc TEXT NULL,
    award_time DATETIME(3) NULL,
    proof_text TEXT NULL,
    proof_files_json TEXT NULL,
    submission_type VARCHAR(32) NOT NULL DEFAULT 'STUDENT',
    status VARCHAR(32) NOT NULL DEFAULT 'SUBMITTED',
    review_stage VARCHAR(32) NOT NULL DEFAULT 'COMMITTEE',
    committee_status VARCHAR(32) NOT NULL DEFAULT 'PENDING',
    committee_reviewer_id BIGINT UNSIGNED NULL,
    teacher_status VARCHAR(32) NOT NULL DEFAULT 'PENDING',
    teacher_reviewer_id BIGINT UNSIGNED NULL,
    withdrawal_status VARCHAR(32) NOT NULL DEFAULT 'NONE',
    return_reason VARCHAR(512) NULL,
    current_revision_no INT NOT NULL DEFAULT 1,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    deleted_at DATETIME(3) NULL DEFAULT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_extra_app_student FOREIGN KEY (student_id) REFERENCES org_student (id),
    CONSTRAINT fk_extra_app_teacher FOREIGN KEY (teacher_id) REFERENCES sys_user (id),
    CONSTRAINT fk_extra_app_period FOREIGN KEY (submission_period_id) REFERENCES extra_submission_period (id),
    CONSTRAINT fk_extra_app_window FOREIGN KEY (submission_window_id) REFERENCES extra_submission_window (id),
    CONSTRAINT fk_extra_app_template FOREIGN KEY (template_id) REFERENCES extra_template (id),
    CONSTRAINT fk_extra_app_item FOREIGN KEY (item_id) REFERENCES extra_template_item (id),
    CONSTRAINT fk_extra_app_level_rule FOREIGN KEY (level_rule_id) REFERENCES extra_template_level_rule (id),
    CONSTRAINT fk_extra_app_author_rule FOREIGN KEY (author_rule_id) REFERENCES extra_template_author_rule (id),
    CONSTRAINT fk_extra_app_committee_rev FOREIGN KEY (committee_reviewer_id) REFERENCES sys_user (id),
    CONSTRAINT fk_extra_app_teacher_rev FOREIGN KEY (teacher_reviewer_id) REFERENCES sys_user (id)
);
CREATE INDEX idx_extra_application_student_year ON extra_application (student_id, academic_year);
CREATE INDEX idx_extra_application_teacher_status ON extra_application (teacher_id, status);
CREATE INDEX idx_extra_application_achievement ON extra_application (student_id, achievement_code);

CREATE TABLE extra_application_event (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    application_id BIGINT UNSIGNED NOT NULL,
    revision_no INT NOT NULL DEFAULT 1,
    event_type VARCHAR(32) NOT NULL,
    from_status VARCHAR(32) NULL,
    to_status VARCHAR(32) NOT NULL,
    review_stage VARCHAR(32) NULL,
    operator_id BIGINT UNSIGNED NOT NULL,
    operator_name VARCHAR(64) NULL,
    operator_role VARCHAR(32) NULL,
    comment VARCHAR(512) NULL,
    snapshot_json TEXT NULL,
    occurred_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    deleted_at DATETIME(3) NULL DEFAULT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_extra_app_event_app FOREIGN KEY (application_id) REFERENCES extra_application (id),
    CONSTRAINT fk_extra_app_event_operator FOREIGN KEY (operator_id) REFERENCES sys_user (id)
);
CREATE INDEX idx_extra_app_event_app_id ON extra_application_event (application_id);

-- ============================================================================
-- Seed Data: 4 Standard Roles
-- ============================================================================

INSERT INTO sys_role (name, description) VALUES
    ('ADMIN', '系统管理员'),
    ('TEACHER', '辅导员/教师'),
    ('COMMITTEE', '班委'),
    ('STUDENT', '学生');
