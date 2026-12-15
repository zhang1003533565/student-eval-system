# 综测核心业务规则与数据不变量

修改成绩导入、加分申报审批、综测计算或组织学籍代码前，必须遵守以下核心业务规则；如新需求与以下规则冲突，须先停止修改并向用户确认。

---

## 1. 本研一体化隔离规则（`education_level`）

- 标准枚举值：`UNDERGRAD`（本科）、`MASTER`（硕士）、`PHD`（博士）；老数据默认 `UNDERGRAD`。
- **规则与榜单强隔离**：
  - `composite_weight`（权重）、`extra_template`（加分模板）、`extra_submission_period`（申报周期）按 `education_level` 隔离，本科生与研究生不得混用权重或合并排名。
  - 研究生场景下允许体育权重为 `0`、不录体育成绩；科研成果分等扩展维度统一写入 `composite_snapshot.dimension_scores_json`。
- **双归属支持**：`org_student.teacher_id` 指向负责综测审批的辅导员；`org_student.advisor_id` 可空，研究生用于记录指导教师。

---

## 2. 加分申报、防重与不可变审批流

- **窗口期强制校验**：学生提交、修改或撤回申报时，后端必须校验对应 `extra_submission_window` 处于 `enabled = true` 且当前时间在 `[start_time, end_time]` 内，不得仅靠前端禁用按钮。
- **科研/竞赛成果防重**：填写 `achievement_code`（如论文 DOI、专利号、证书编号）时，必须校验同一学生跨学年不可重复使用同一成果加分，多人合作时受 `extra_template_item.max_authors` 与 `same_event_max_count` 约束。
- **审批流不可变留痕**：
  - 每次提交、退回、班委初审、教师终审、申请撤回、撤回审批，必须在同一事务中向 `extra_application_event` 追加一条不可变事件记录（含 `from_status`、`to_status`、`operator_id`、`snapshot_json`）。
  - 禁止修改或删除历史 `extra_application_event` 记录；撤回后的修改通过递增 `current_revision_no` 追踪。

---

## 3. 综测计算与快照一致性

- **读快照、写重算**：榜单与成绩查询统一读取 `composite_snapshot`，禁止在查询接口里实时全量重算所有学生成绩。
- **重算必留痕**：每次触发综测重算必须在同一事务中写入 `composite_refresh_log`（记录操作人、学年、范围与影响人数）。
- **只计入终审通过的加分**：综测计算仅汇总 `extra_application` 中终审通过且未撤回、未软删除的记录。

---

## 4. 成绩批量导入与可撤销性

- 每次 Excel 批量导入必须生成唯一的 `score_import_batch`，并将每条新增/更新/未变更记录写入 `score_import_item`（保留 `previous_score` 与 `current_score`）。
- 撤销导入时必须校验 `undone = false`（防重复撤销），并严格按 `previous_score` 回滚或软删除本次新建记录；撤销完成后同步提示重算受影响班级的综测快照。

---

## 5. 软删除与主数据保护

- 所有业务表删除默认写入 `deleted_at = NOW(3)`，禁止随意物理删除历史学年、学生、成绩、加分申报及审批记录。
- 已有成绩或申报记录关联的学院、专业、班级、学生、科目、模板，禁止直接删除，只允许停用（`status` / `enabled`）或走受控软删除流程。
