# 后端 Java、API、权限与测试规范

## 1. Java 代码分层与命名

- 严格遵守 `Controller → Service → Repository → Entity` 单向依赖：
  - **Controller**：仅负责参数校验、调用 Service 与封装响应；禁止写业务逻辑或直接调 Repository。
  - **Service**：负责业务逻辑、数据范围校验与 `@Transactional` 事务边界。
  - **Repository**：仅负责数据库访问与定制查询（避免 N+1，必要时使用 DTO 投影或批量查询）。
  - **Entity**：与 [DATABASE_NAMING_CONVENTIONS.md](./DATABASE_NAMING_CONVENTIONS.md) 标准表一一对应；**禁止将 Entity 直接作为复杂接口响应返回**，统一使用 DTO。
- 命名一致：同一业务对象在各层保持统一核心词，例如 `ExtraApplication` → `ExtraApplicationRepository` → `ExtraApplicationService` → `ExtraApplicationController` → `ExtraApplicationListItemResponse` / `ExtraApplicationDetailResponse` / `CreateExtraApplicationRequest`。

---

## 2. REST API 命名与契约

- 路径统一使用 `/api/<module>/<plural-resources>`（全小写 `kebab-case`，资源用复数），例如：
  - `GET /api/org/students`
  - `POST /api/score/imports`
  - `POST /api/composite/snapshots/refresh`
  - `GET /api/extra/applications`
  - `POST /api/extra/applications/{id}/review`
- 所有列表接口默认分页（`page`、`size`），返回轻量 `*ListItemResponse` 与统一分页元数据（`items`、`total`、`page`、`size`）。
- 写操作返回受影响 ID、最新状态与必要提示，不默认返回整张关联详情大对象。
- 每次新增或修改接口及 DTO，必须同步维护 Swagger / OpenAPI 注解（`@Tag`、`@Operation`、字段说明与权限说明）。

---

## 3. 接口权限与数据范围红线（最小权限原则）

本系统共 4 类标准角色：`ADMIN`（管理员）、`TEACHER`（辅导员/教师）、`COMMITTEE`（班委）、`STUDENT`（学生）。

- **禁止默认放开**：所有接口必须显式声明允许的角色，不得依赖宽泛的 `authenticated()`；`permitAll()` 仅限登录接口与经确认的必要健康检查端点。
- **行级数据范围必须在 Service 层强制校验**（不可仅靠前端传参或隐藏按钮）：
  - `STUDENT`：只能查看/申报/撤回**本人**数据（`student_id == currentStudentId`）。
  - `COMMITTEE`：只能初审**本班**学生申报，不得越班审批或终审。
  - `TEACHER`：只能管理与审批**所辖班级/所带学生**（及研究生导师仅查看本人指导学生）。
  - `ADMIN`：全局管理权限。

---

## 4. 测试命名与同步更新规则

- 测试分层：
  - 单元测试：`*ServiceTest`（核心规则、计分、状态机、权限越权校验）
  - 接口/切片测试：`*ControllerTest`（路径、参数校验、状态码、角色 401/403）
  - 持久化/迁移测试：空库 Flyway 迁移与关键唯一约束验证
- **强制同步规则**：修改 DTO 校验注解、异常消息、状态流转或权限配置时，必须同步更新对应测试断言，不得删除或跳过失败测试。
- **权限接口必测 4 类用例**：未登录返回 `401`、允许角色成功、无权角色返回 `403`、涉及本人/本班数据时跨人越权被拒绝。
