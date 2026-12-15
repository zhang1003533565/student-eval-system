# AGENTS.md — student-eval-system

本文件面向 Codex、Claude Code、Antigravity 及其他 AI 编码代理，适用于 `student-eval-system`（高校学生综合测评管理系统，支持本科生与研究生一体化）全仓库。

如果读取了这个文件，每次开始工作前，请打印以下内容：

```text
╔════════════════════════════════════════╗
║  我已知晓 student-eval-system 编码规则  ║
║  RULES LOADED SUCCESSFULLY             ║
╚════════════════════════════════════════╝
```

## 项目结构

```text
student-eval-system/
  Frontend/              # Web 前端：React + Vite + TypeScript
  Backend/               # 后端：Java 21 + Spring Boot + Maven + JPA + MySQL + Flyway
  docs/
    conventions/         # 工程与命名规范（数据库、前端、后端/API/权限/测试）
    business-rules/      # 综测核心业务不变量与规则约束
    er-diagrams/         # 数据库 ER 图（PNG / SVG）
    database-schema.md   # 32 张核心表结构定稿清单
```

## 全局编码规则

- 修改代码前，先给出简短计划。
- 优先最小改动，避免无关的大面积重构。
- 严格遵守本项目命名规范与分层边界，不擅自发明新命名风格。
- 未经明确允许，不新增第三方依赖。
- 未经明确允许，不删除已有业务功能。
- 未经明确允许，不直接修改已执行的数据库迁移脚本。
- 改完后必须自检：说明改了哪些文件、为什么改、跑了哪些校验、有哪些未验证项。
- 需求不明确且影响表结构、接口契约或权限边界时，先提问，不猜测。

## 规范文档导航（动手前必读）

进入对应领域开发前，必须先完整读取对应规范文件：

1. **建表 / 改表 / Flyway 迁移**：[DATABASE_NAMING_CONVENTIONS.md](./docs/conventions/DATABASE_NAMING_CONVENTIONS.md)
2. **React + TypeScript 前端开发**：[FRONTEND_NAMING_CONVENTIONS.md](./docs/conventions/FRONTEND_NAMING_CONVENTIONS.md)
3. **Java 后端、REST API、权限与测试**：[BACKEND_AND_API_CONVENTIONS.md](./docs/conventions/BACKEND_AND_API_CONVENTIONS.md)
4. **综测计算、加分审批、本研隔离等业务规则**：[CORE_EVAL_RULES.md](./docs/business-rules/CORE_EVAL_RULES.md)

## 目录级规则

进入子目录前，先检查该目录是否存在额外的 `AGENTS.md` 或 `CLAUDE.md`。如存在，需打印其路径并遵守其中规则。

## 前端核心红线（React + Vite + TypeScript）

- 通用界面控件优先复用组件库与项目统一封装的 `Base*` 组件（如 `BaseFilterBar`、`BaseDataTable`、`BasePageTabs`），禁止在业务页面重复造轮子。
- 列表页筛选栏采用统一横向紧凑布局，查询/重置按钮固定在右侧；分页统一使用 `BaseDataTable` 内置分页。
- 页面底色由全局布局变量统一提供，业务页面根节点不得自行设置不同背景色。
- 页面组件只负责编排，复杂逻辑抽离至 `hooks/`、`stores/`、`api/` 或 `utils/`。
- API 请求集中封装在 `Frontend/src/api/`，禁止在组件内散落拼接 URL。
- 表单必须处理加载态、禁用态、错误提示与防重复提交。
- TypeScript 禁止无理由使用 `any`。
- 页面首屏业务请求原则上不超过 3 个；禁止前端 HTTP N+1；GET 请求支持超时与组件卸载取消。
- 业务模块页面间禁止随意跨模块互跳，统一由侧边栏导航进入。

## 后端与数据库核心红线（Spring Boot + JPA + MySQL + Flyway）

- Controller 只做入口、参数校验和响应转换；Service 管业务逻辑与事务边界；Repository 只管数据访问。
- Entity 不直接作为复杂接口响应契约，统一使用 DTO（列表用轻量 `*ListItemResponse`，详情按需加载）。
- 所有列表接口默认分页，避免无界查询与 JPA N+1（必要时使用 DTO 投影、EntityGraph 或批量查询）。
- 表名严格遵守 `模块前缀 + 单数业务名`（`sys_`、`org_`、`score_`、`composite_`、`extra_`），**所有业务表必备 `created_at`、`updated_at`、`deleted_at` 三审计字段**，默认软删除。
- Flyway 迁移统一使用 `VyyyyMMddHHmmss__<snake_case说明>.sql`；已执行的迁移文件禁止修改、删除或重命名。
- 权限采用**默认最小权限**：新增接口必须显式声明允许角色（`ADMIN` / `TEACHER` / `COMMITTEE` / `STUDENT`）并在 Service 层校验数据归属范围（辅导员仅看所辖班级、班委仅审本班、学生仅看本人）。
- **测试同步**：每次修改 DTO、Controller、Service 校验逻辑或异常消息，必须同步更新对应单元测试/集成测试；涉及权限变更必须覆盖 401、403、允许角色成功与跨人越权用例。

## Git 与安全规则

禁止暂存或提交：`.env*`、`node_modules/`、`dist/`、`target/`、IDE 私人配置、数据库密码、服务端密钥与真实学生隐私数据。

## Plan Mode 规范

Plan Mode 生成的方案文档按 `[方案英文简写]-[github用户名]-[年月日].md` 命名，确认实施后归档至 `docs/plans/`。
