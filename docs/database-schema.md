# Marking System V2 最终精简表结构定稿（32 张表 · 314 个字段）

> **瘦身成果**：从原项目的 **52 张表 / 600 字段** → 精简为 **32 张表 / 314 字段**（表数量减少 **38%**，字段减少 **48%**），无冗余双写、无废弃模块，并原生预留**研究生综测扩展口**。
>
> *(说明：本定稿按单角色模式去掉了 `user_roles`，统一使用 `users.role_id`；如未来确需一人多角色，随时补回 `user_roles` 即可。)*

---

## 模块 01：用户权限与组织架构（7 张 · 51 字段）

### 1. `users`（用户账号 · 9 字段）
| 字段名 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| `id` | `BIGINT` | PK | 主键 |
| `username` | `VARCHAR(64)` | UK | 登录账号 |
| `password` | `VARCHAR(255)` | NOT NULL | 密码哈希 |
| `nickname` | `VARCHAR(64)` | | 显示姓名/昵称 |
| `role_id` | `BIGINT` | FK → `roles.id` | 角色编号 |
| `avatar_url` | `VARCHAR(512)` | | 头像地址 |
| `password_reset_required` | `BOOLEAN` | DEFAULT TRUE | 首次登录强制改密 |
| `created_at` | `DATETIME` | | 创建时间 |
| `updated_at` | `DATETIME` | | 更新时间 |

### 2. `roles`（角色 · 5 字段）
- `id (PK)`, `name (UK)`, `description`, `created_at`, `updated_at`

### 3. `colleges`（学院 · 5 字段）
- `id (PK)`, `name`, `status`, `created_at`, `updated_at`

### 4. `majors`（专业 · 6 字段）
- `id (PK)`, `college_id (FK → colleges.id)`, `name`, `status`, `created_at`, `updated_at`

### 5. `grades`（年级 · 5 字段）
- `id (PK)`, `name (UK)`, `status`, `created_at`, `updated_at`

### 6. `classes`（班级 · 10 字段）
- `id (PK)`, `college_id (FK)`, `major_id (FK)`, `teacher_id (FK → users.id)`, `name`, `grade`, **`education_level`（`UNDERGRAD`/`MASTER`/`PHD`）**, `status`, `created_at`, `updated_at`

### 7. `students`（学生信息 · 11 字段）
| 字段名 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| `id` | `BIGINT` | PK | 主键 |
| `user_id` | `BIGINT` | UK, FK → `users.id` | 关联登录账号 |
| `student_no` | `VARCHAR(64)` | UK | 学号 |
| `name` | `VARCHAR(64)` | NOT NULL | 学生姓名 |
| `class_id` | `BIGINT` | FK → `classes.id` | 所属班级（替代原纯文本 `class_name`） |
| `teacher_id` | `BIGINT` | FK → `users.id` | 负责辅导员 |
| `advisor_id` | `BIGINT` | FK → `users.id` (可空) | **研究生导师编号**（本科留空） |
| `education_level` | `VARCHAR(20)` | DEFAULT `'UNDERGRAD'` | **培养层次**（本/硕/博） |
| `phone` | `VARCHAR(30)` | | 联系电话 |
| `created_at` | `DATETIME` | | 创建时间 |
| `updated_at` | `DATETIME` | | 更新时间 |

---

## 模块 02：学年、课程与成绩导入（9 张 · 78 字段）

### 8. `academic_years`（学年 · 6 字段）
- `id (PK)`, `name (UK)`, `status`, `is_current`, `created_at`, `updated_at`

### 9. `subjects`（科目主表，原 `subject_rain` · 5 字段）
- `id (PK)`, `subject_name (UK)`, `category`, `deleted`, `deleted_at`

### 10. `subject_scores`（学生单科成绩，原 `subject_score_rain` · 7 字段）
- `id (PK)`, `student_id (FK → students.id)`, `subject_id (FK → subjects.id)`, `semester`, `score`, `created_at`, `updated_at`
- *(唯一约束：`student_id + subject_id + semester`)*

### 11. `moral_education`（德育成绩 · 10 字段）
- `id (PK)`, `student_id (FK)`, `academic_year`, `semester`, `activity_score`, `second_class_score`, `bonus_score`, `total_score`, `created_at`, `updated_at`

### 12. `intellectual_education`（智育成绩 · 9 字段）
- `id (PK)`, `student_id (FK)`, **`academic_year`**, `semester`, `course_score`, `bonus_score`, `total_score`, `created_at`, `updated_at`

### 13. `physical_education`（体育成绩 · 10 字段）
- `id (PK)`, `student_id (FK)`, **`academic_year`**, `semester`, `raw_score`, `percentage`, `bonus_score`, `total_score`, `created_at`, `updated_at`

### 14. `score_import_batch`（成绩导入批次 · 12 字段）
- `id (PK VARCHAR)`, `semester`, `class_name`, `created_score_count`, `updated_score_count`, `unchanged_score_count`, `error_count`, `undone`, `created_by_user_id (FK)`, `created_by_name`, `created_by_role`, `created_at`

### 15. `score_import_item`（成绩导入明细 · 10 字段）
- `id (PK)`, `batch_id (FK)`, `score_id`, `action_type`, `previous_score`, `current_score`, `student_id (FK)`, `subject_id (FK)`, `semester`, `created_at`

### 16. `score_import_resource_item`（导入资源明细 · 6 字段）
- `id (PK)`, `batch_id (FK)`, `resource_type`, `resource_id`, `resource_name`, `created_at`

---

## 模块 03：综测计算与规则快照（6 张 · 68 字段）

### 17. `composite_score_weights`（综测权重配置 · 10 字段）
- `id (PK)`, **`education_level`**, `moral_base_weight`, `moral_extra_weight`, `intellectual_base_weight`, `intellectual_extra_weight`, `physical_base_weight`, `physical_extra_weight`, `created_at`, `updated_at`

### 18. `composite_subject_configs`（综测科目配置 · 9 字段）
- `id (PK)`, `academic_year`, `major_id (FK)`, `grade`, `class_name`, `subject_id (FK)`, `composite_category`, `created_at`, `updated_at`

### 19. `composite_physical_full_score_class_rules`（体育满分班级规则 · 7 字段）
- `id (PK)`, `academic_year`, `class_name`, `full_score_enabled`, `updated_by_user_id (FK)`, `created_at`, `updated_at`

### 20. `second_class_score_rules`（第二课堂加分规则 · 8 字段）
- `id (PK)`, `label`, `min_score`, `max_score`, `moral_score`, `sort_order`, `created_at`, `updated_at`

### 21. `composite_score_snapshots`（综测成绩快照 · 25 字段）
| 字段分组 | 字段列表 |
| --- | --- |
| **定位与排名（9）** | `id (PK)`, `academic_year`, `scope_type`, `scope_owner_id (FK)`, `class_name`, `student_id (FK)`, `major_id (FK)`, `grade`, `rank_no` |
| **三育原始/加分（6）** | `moral_base_score`, `moral_extra_score`, `intellectual_base_score`, `intellectual_extra_score`, `physical_base_score`, `physical_extra_score` |
| **三育加权分（6）** | `weighted_moral_base_score`, `weighted_moral_extra_score`, `weighted_intellectual_base_score`, `weighted_intellectual_extra_score`, `weighted_physical_base_score`, `weighted_physical_extra_score` |
| **总分与扩展明细（4）** | `total_score`, **`dimension_scores_json`（整合三育明细 + 研究生科研维度分）**, `updated_by_user_id (FK)`, `created_at`, `updated_at` |

### 22. `composite_score_refresh_logs`（综测刷新日志 · 9 字段）
- `id (PK)`, `academic_year`, `scope_type`, `scope_owner_id (FK)`, `updated_by_user_id (FK)`, `updated_by_name`, `updated_by_role`, `refresh_count`, `created_at`

---

## 模块 04：加分模板与申报审批（10 张 · 117 字段）

### 23. `extra_score_templates`（加分模板 · 11 字段）
- `id (PK)`, **`education_level`**, `name`, `score_type`, `max_score`, `description`, `proof_requirement`, `creator_id (FK)`, `status`, `created_at`, `updated_at`

### 24. `extra_score_template_groups`（模板分组 · 8 字段）
- `id (PK)`, `template_id (FK)`, `group_name`, `max_score`, `same_event_best_only`, `sort_order`, `created_at`, `updated_at`

### 25. `extra_score_template_items`（模板细项 · 12 字段）
- `id (PK)`, `template_id (FK)`, `group_id (FK)`, `item_name`, `description`, `max_authors`, `same_event_max_count`, `score_direction`, `sort_order`, `status`, `created_at`, `updated_at`

### 26. `extra_score_template_item_level_rules`（细项级别规则 · 7 字段）
- `id (PK)`, `item_id (FK)`, `level_name`, `score`, `sort_order`, `created_at`, `updated_at`

### 27. `extra_score_template_item_author_rules`（作者顺位规则 · 10 字段）
- `id (PK)`, `item_id (FK)`, `level_rule_id (FK)`, `author_label`, `mode`, `ratio`, `fixed_score`, `sort_order`, `created_at`, `updated_at`

### 28. `teacher_extra_score_templates`（教师关联模板 · 6 字段）
- `id (PK)`, `teacher_id (FK)`, `score_type`, `template_id (FK)`, `created_at`, `updated_at`

### 29. `extra_score_submission_periods`（申报周期 · 15 字段）
- `id (PK)`, `batch_code (UK)`, `academic_year`, **`education_level`**, `teacher_id (FK)`, `period_type`, `period_no`, `display_name`, `start_time`, `end_time`, `status`, `settled_at`, `created_by`, `created_at`, `updated_at`

### 30. `extra_score_submission_windows`（申报时间窗口 · 9 字段）
- `id (PK)`, `period_id (FK)`, `class_name`, `teacher_id (FK)`, `enabled`, `start_time`, `end_time`, `created_at`, `updated_at`

### 31. `extra_score_applications`（加分申报记录 · 27 字段，从 57 字段瘦身而来）
| 字段分组 | 字段列表 |
| --- | --- |
| **归属与周期（6）** | `id (PK)`, `student_id (FK)`, `teacher_id (FK)`, `academic_year`, `submission_period_id (FK)`, `submission_window_id (FK)` |
| **规则与计分（8）** | `score_type`, `template_id (FK)`, `item_id (FK)`, `level_rule_id (FK)`, `author_rule_id (FK)`, `score_direction`, `base_score`, `author_ratio`, `expected_score` |
| **申报与证明（6）** | `cert_name`, **`achievement_code`（DOI/专利号防重）**, `detail_desc`, `award_time`, `proof_text`, **`proof_files_json`（统一多图/PDF）** |
| **状态与审批（7）** | `submission_type`, `status`, `review_stage`, `committee_status`, `committee_reviewer_id (FK)`, `teacher_status`, `teacher_reviewer_id (FK)`, `withdrawal_status`, `return_reason`, `current_revision_no`, `created_at`, `updated_at` |

### 32. `extra_score_application_events`（申报审批事件 · 13 字段）
- `id (PK)`, `application_id (FK)`, `revision_no`, `event_type`, `from_status`, `to_status`, `review_stage`, `operator_id (FK)`, `operator_name`, `operator_role`, `comment`, `snapshot_json`, `occurred_at`
