# 数据库建表与命名规范

## 1. 适用范围

本规范适用于 `student-eval-system` 后端所有 MySQL 业务表、字段、索引、唯一约束、外键、检查约束和 Flyway 迁移脚本。

---

## 2. 通用命名规则

- 全部使用小写英文字母、数字和下划线（`snake_case`）。
- **表名统一采用「业务模块前缀 + 单数业务名」**，禁止复数表名，禁止开发人员姓名、临时编号（如旧项目 `subject_rain`）及无意义的 `info`、`data`、`list`。
- 主键统一使用 `id`（`BIGINT UNSIGNED AUTO_INCREMENT` 或显式业务批次串）。
- 外键统一使用 `<目标对象>_id`（例如 `student_id`、`class_id`、`template_id`）。
- 字段语义后缀统一：
  - 时间点：`_at`（如 `occurred_at`、`settled_at`）
  - 纯日期：`_date`（如 `award_date`、`start_date`）
  - 状态：`_status`（或单状态表用 `status`）
  - 启停开关：`enabled`（`TINYINT(1)` / `BOOLEAN`）
  - 软删除时间：`deleted_at`
  - JSON 扩展列：`_json`（如 `dimension_scores_json`、`proof_files_json`）

---

## 3. 必备审计字段（强制）

所有新建业务表（含主档案表、业务流程表、规则配置表、审计日志表）必须包含以下 3 个字段：

| 字段 | 类型与约束 | 说明 |
| --- | --- | --- |
| `created_at` | `DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)` | 创建时间 |
| `updated_at` | `DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3)` | 最后更新时间 |
| `deleted_at` | `DATETIME(3) NULL DEFAULT NULL` | 软删除时间，`NULL` 表示未删除 |

- 禁止使用 `create_time`、`update_time`、`delete_time` 等混用命名。
- 业务查询默认过滤 `deleted_at IS NULL`；删除默认走软删除，禁止随意物理删除。
- 不可变事件/日志表（如 `extra_application_event`、`composite_refresh_log`）同样保留三字段以保证表结构统一，但业务层禁止修改或删除。

---

## 4. 业务模块前缀

| 前缀 | 模块范围 | 示例 |
| --- | --- | --- |
| `sys_` | 系统账号与角色权限 | `sys_user`、`sys_role` |
| `org_` | 院系、专业、年级、班级与学生学籍 | `org_student`、`org_class` |
| `score_` | 学年、科目、单科/三育成绩与导入审计 | `score_subject`、`score_import_batch` |
| `composite_` | 综测权重、科目配置、特例规则、快照与刷新日志 | `composite_snapshot`、`composite_weight` |
| `extra_` | 加分模板树、申报周期/窗口、申报单与审批事件 | `extra_template`、`extra_application` |

---

## 5. 索引与约束命名

| 类型 | 命名格式 | 示例 |
| --- | --- | --- |
| 唯一索引 | `uk_<表名>_<字段>` | `uk_org_student_student_no` |
| 普通索引 | `idx_<表名>_<字段>` | `idx_extra_application_student_year` |
| 外键约束 | `fk_<子表>_<父表>` | `fk_org_student_org_class` |
| 检查约束 | `chk_<表名>_<规则>` | `chk_org_student_education_level` |

*(注：联合索引名需控制在 MySQL 64 字符上限内。)*

---

## 6. Flyway 迁移规范

- 基线文件：`Backend/src/main/resources/db/migration/V20261215000000__init_schema.sql`（按实际初始化时间戳命名）。
- 后续变更统一使用 `VyyyyMMddHHmmss__<snake_case说明>.sql`，版本号严格递增，禁止重号或倒序。
- **已执行的迁移文件禁止修改、删除或重命名**；任何字段调整必须新增后续迁移脚本。
- 新增或重命名表前，必须同步更新下方「标准表清单」。

---

## 7. 标准表清单与 Entity 映射总表（32 张核心表）

| # | 新标准表名 | 原项目表名 | Java Entity | 中文名 |
| --- | --- | --- | --- | --- |
| 1 | `sys_user` | `users` | `SysUser` | 用户账号 |
| 2 | `sys_role` | `roles` | `SysRole` | 系统角色 |
| 3 | `org_college` | `colleges` | `OrgCollege` | 学院 |
| 4 | `org_major` | `majors` | `OrgMajor` | 专业 |
| 5 | `org_grade` | `grades` | `OrgGrade` | 年级 |
| 6 | `org_class` | `classes` | `OrgClass` | 班级（含 `education_level`） |
| 7 | `org_student` | `students` | `OrgStudent` | 学生学籍（含 `class_id`、`education_level`、`advisor_id`） |
| 8 | `score_academic_year` | `academic_years` | `ScoreAcademicYear` | 学年字典 |
| 9 | `score_subject` | `subject_rain` | `ScoreSubject` | 科目主表 |
| 10 | `score_subject_record` | `subject_score_rain` | `ScoreSubjectRecord` | 学生单科成绩 |
| 11 | `score_moral_record` | `moral_education` | `ScoreMoralRecord` | 德育基础成绩 |
| 12 | `score_intellectual_record` | `intellectual_education` | `ScoreIntellectualRecord` | 智育基础成绩 |
| 13 | `score_physical_record` | `physical_education` | `ScorePhysicalRecord` | 体育基础成绩 |
| 14 | `score_import_batch` | `score_import_batch` | `ScoreImportBatch` | 成绩导入批次 |
| 15 | `score_import_item` | `score_import_item` | `ScoreImportItem` | 成绩导入明细 |
| 16 | `score_import_resource` | `score_import_resource_item` | `ScoreImportResource` | 导入关联资源 |
| 17 | `composite_weight` | `composite_score_weights` | `CompositeWeight` | 综测权重配置（含 `education_level`） |
| 18 | `composite_subject_config` | `composite_subject_configs` | `CompositeSubjectConfig` | 综测科目配置 |
| 19 | `composite_physical_rule` | `composite_physical_full_score_class_rules` | `CompositePhysicalRule` | 体育满分班级规则 |
| 20 | `composite_second_class_rule` | `second_class_score_rules` | `CompositeSecondClassRule` | 第二课堂加分规则 |
| 21 | `composite_snapshot` | `composite_score_snapshots` | `CompositeSnapshot` | 综测成绩快照（含 `dimension_scores_json`） |
| 22 | `composite_refresh_log` | `composite_score_refresh_logs` | `CompositeRefreshLog` | 综测刷新日志 |
| 23 | `extra_template` | `extra_score_templates` | `ExtraTemplate` | 加分模板（含 `education_level`） |
| 24 | `extra_template_group` | `extra_score_template_groups` | `ExtraTemplateGroup` | 模板分组 |
| 25 | `extra_template_item` | `extra_score_template_items` | `ExtraTemplateItem` | 模板细项 |
| 26 | `extra_template_level_rule` | `extra_score_template_item_level_rules` | `ExtraTemplateLevelRule` | 细项级别规则 |
| 27 | `extra_template_author_rule` | `extra_score_template_item_author_rules` | `ExtraTemplateAuthorRule` | 作者顺位规则 |
| 28 | `extra_teacher_template` | `teacher_extra_score_templates` | `ExtraTeacherTemplate` | 教师关联模板 |
| 29 | `extra_submission_period` | `extra_score_submission_periods` | `ExtraSubmissionPeriod` | 申报周期（含 `education_level`） |
| 30 | `extra_submission_window` | `extra_score_submission_windows` | `ExtraSubmissionWindow` | 申报时间窗口 |
| 31 | `extra_application` | `extra_score_applications` | `ExtraApplication` | 加分申报记录（含 `achievement_code`、`proof_files_json`） |
| 32 | `extra_application_event` | `extra_score_application_events` | `ExtraApplicationEvent` | 申报审批事件 |
