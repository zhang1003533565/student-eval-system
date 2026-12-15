# Web 前端规范（React + Vite + TypeScript）

## 1. 适用范围

本规范适用于 `Frontend/src/` 下的 React、TypeScript、状态管理、路由、API 模块与前端测试代码。

---

## 2. 基本命名原则

- 使用完整、准确的英文业务词，禁止拼音、开发者姓名和无意义的 `data`、`info`、`manage`、`CommonPage`。
- **前后端词表严格一致**（同一业务对象在数据库、Java、API 与前端使用相同核心模块词）：

| 数据库前缀 | Java 模块词 | 前端模块词 | 页面 / API 示例 |
| --- | --- | --- | --- |
| `sys_` | `Sys` / `System` | `system` | `SystemUserPage.tsx`、`systemUsers.ts` |
| `org_` | `Org` / `Organization` | `org` | `OrgStudentPage.tsx`、`orgStudents.ts` |
| `score_` | `Score` | `score` | `ScoreImportPage.tsx`、`scoreImports.ts` |
| `composite_` | `Composite` | `composite` | `CompositeSnapshotPage.tsx`、`compositeSnapshots.ts` |
| `extra_` | `Extra` | `extra` | `ExtraApplicationPage.tsx`、`extraApplications.ts` |

- 组件与 TypeScript 类型使用 `UpperCamelCase`；Hook 以 `use` 开头（`useExtraApplications.ts`）；普通变量/函数/API 文件使用 `lowerCamelCase`；常量使用 `UPPER_SNAKE_CASE`。
- 路由路径使用小写连字符 `kebab-case`（例如 `/extra/applications`、`/composite/snapshots`）。
- TypeScript 禁止无理由使用 `any`；API 请求与响应必须有显式接口类型定义。

---

## 3. 目录结构约定

```text
Frontend/src/
  api/            # 按业务模块封装请求与类型（禁止在页面内直接写 fetch/axios）
  components/
    base/         # 跨模块统一基础组件（BaseFilterBar、BaseDataTable、BasePageTabs 等）
    <module>/     # 模块专属业务组件（如 components/extra/、components/composite/）
  hooks/          # 可复用自定义 Hooks
  layouts/        # 全局布局与导航壳
  pages/
    <module>/     # 路由页面，统一以 Page.tsx 结尾（如 ExtraApplicationPage.tsx）
  router/         # 路由表与角色守卫
  stores/         # 全局状态（鉴权、当前学年、字典缓存）
  styles/         # 全局样式与 Design Tokens（统一页面底色变量）
  types/          # 公共类型与枚举定义
  utils/          # 纯工具函数
```

---

## 4. 组件复用与界面一致性红线

- **基础组件优先复用**：列表页筛选栏必须复用 `BaseFilterBar` / `BaseFilterField`（横向紧凑排列，查询/重置按钮固定右侧）；表格分页统一使用 `BaseDataTable` 内置分页；页内并列分类统一复用 `BasePageTabs`。
- **禁止页面各自为政**：业务页面不得重复实现面包屑/顶栏标题区，不得覆盖全局页面底色变量（`--color-page-bg`），表格标题栏只保留标题、状态标签与操作按钮，不塞入大段解释文字。
- **表单交互完备**：所有提交/审批/导入表单必须完整处理 `loading`、按钮禁用、错误提示、成功反馈与防重复提交。
- **模块边界清晰**：不同角色/业务模块页面之间禁止随意互跳，模块切换统一由全局侧边栏导航提供。

---

## 5. 接口调用与性能红线

- **首屏请求控制**：普通列表页首屏业务请求原则上不超过 **3 个**；看板/首页统计优先由后端提供按角色裁剪的聚合接口，禁止前端发一堆 `size=1` 请求拼数字。
- **禁止前端 HTTP N+1**：禁止先拉列表再循环逐条查详情或子资源；级联选择按需加载，大下拉框使用远程搜索 + 分页。
- **请求可取消**：所有 GET 请求必须支持超时与 `AbortController` 取消，路由切换或筛选变化时旧响应不得覆盖新结果。
- **列表轻量化**：列表页只消费轻量 `*ListItemResponse`，附件预览、审批事件流等大字段在打开详情抽屉时再按需请求。
