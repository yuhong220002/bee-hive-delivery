# AI客服行业知识问答 CRUD 技术方案

## 1. 目标与需求对齐

- 目标摘要：
  - 为 `apps/web/src/views/modules/AiSettingsView.tsx` 中“Q&A / 行业知识”区域补齐真实的服务端 CRUD，替换当前仅停留在前端本地 state 的实现。
  - 让 `apps/web` 与 `apps/server` 形成最小可用闭环：列表、详情、创建、编辑、删除。
  - 保持现有多租户约束：租户 ID 仅从 `X-Tenant-Id` Header 获取，所有读写都按租户隔离。
- 非目标摘要：
  - 不实现知识导入后端。
  - 不实现分页、搜索、排序筛选、批量操作。
  - 不实现行业信息文本区持久化。
  - 不实现历史 mock 数据迁移、回填或兼容层。
  - 不实现向量检索、Embedding、问答命中策略等 AI 检索增强。

## 2. 现状与复用点

- 前端现状：
  - `AiSettingsView.tsx` 已存在 Q&A 区块，字段为 `question`、`answer`。
  - 新建、编辑、删除当前只修改组件本地状态 `knowledgeData`。
  - 页面上存在“导入”入口，但当前仅调用一个不存在稳定后端契约的临时接口，不属于这次最小 CRUD 范围。
- 后端现状：
  - `apps/server` 中没有独立的行业知识 / Q&A 模块。
  - 可复用样板：
    - `com.xiaoyi.aiproduct.controller.AiProductController`
    - `com.xiaoyi.aiproduct.service.AiProductService`
    - `com.xiaoyi.aiproduct.repository.AiProductRepository`
    - `com.xiaoyi.common.model.BaseModel`
    - `com.xiaoyi.common.model.ApiResponse`
    - `com.xiaoyi.common.tenant.TenantContextAccessor`
- 基线约束：
  - `server` 端实体继承 `BaseModel`。
  - Repository 必须标注 `@TenantFiltering`，查询必须带 tenantId 条件。
  - Controller 使用 `@Controller + @Secured + @ExecuteOn(TaskExecutors.BLOCKING)`。
  - 持久化表结构通过 Flyway 迁移新增。

## 3. 方案总览

- 一句话方案：
  - 新增 `industryknowledge` 后端模块与 `industryKnowledgeService.ts` 前端服务，把 `AiSettingsView` 的 Q&A 区块从本地 mock CRUD 切到真实接口 CRUD。
- 影响面：
  - `apps/server`：新增一张行业知识表、实体、仓储、服务、控制器、DTO、异常与测试。
  - `apps/web`：新增行业知识服务文件，改造 `AiSettingsView` 的知识加载/保存/删除逻辑与测试。
  - `docs/技术设计`：新增本技术方案并在末尾维护任务执行记录。
- 关键取舍：
  - 取舍 1：使用独立模块 `industryknowledge`，而不是硬塞进 `aimodel` 或 `aiproduct`，因为该数据模型简单且职责单一。
  - 取舍 2：v1 允许问题文本重复，不额外引入唯一约束或冲突语义，避免凭空添加业务规则。
  - 取舍 3：保留现有 `DataTable` 组件不动，前端通过列表索引定位对应知识项 ID，最小化 UI 改动。
  - 取舍 4：直接移除知识区块“导入”入口，而不是补一套导入后端，避免任务范围失控且界面出现伪可用能力。

## 4. 详细设计

### 4.1 模块边界

- 后端模块：`com.xiaoyi.industryknowledge`
  - `controller/IndustryKnowledgeController`
  - `service/IndustryKnowledgeService`
  - `repository/IndustryKnowledgeRepository`
  - `entity/IndustryKnowledge`
  - `dto/CreateIndustryKnowledgeRequest`
  - `dto/UpdateIndustryKnowledgeRequest`
  - `dto/IndustryKnowledgeResponse`
  - `exception/IndustryKnowledgeNotFoundException`
- 前端模块：
  - `apps/web/src/lib/industryKnowledgeService.ts`
  - `apps/web/src/views/modules/AiSettingsView.tsx`

### 4.2 数据模型

- 新增表：`xy_industry_knowledge`
- 字段：
  - `id varchar(26) primary key`
  - `tenant_id varchar(100) not null`
  - `created_time timestamp not null`
  - `updated_time timestamp not null`
  - `question varchar(500) not null`
  - `answer text not null`
- 索引：
  - `idx_xy_industry_knowledge_tenant_updated_time (tenant_id, updated_time)`
- 不新增唯一约束。

### 4.3 API 契约

| API | 方法 | 路径 | 说明 |
| --- | --- | --- | --- |
| 列表 | `GET` | `/api/admin/v1/industry-knowledge` | 返回当前租户全部知识，按 `updatedTime desc` |
| 详情 | `GET` | `/api/admin/v1/industry-knowledge/{knowledgeId}` | 返回单条知识 |
| 创建 | `POST` | `/api/admin/v1/industry-knowledge` | 创建知识 |
| 更新 | `PUT` | `/api/admin/v1/industry-knowledge/{knowledgeId}` | 更新知识 |
| 删除 | `DELETE` | `/api/admin/v1/industry-knowledge/{knowledgeId}` | 删除知识 |

- 创建/更新请求：

```json
{
  "question": "这款精华适合什么肤质？",
  "answer": "适合干性至混合性肌肤，建议先做局部试用。"
}
```

- 响应数据：

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "id": "01HV...",
    "question": "这款精华适合什么肤质？",
    "answer": "适合干性至混合性肌肤，建议先做局部试用。",
    "createdTime": "2026-04-19 12:00:00",
    "updatedTime": "2026-04-19 12:00:00"
  }
}
```

- 校验规则：
  - `question`: `@NotBlank @Size(max = 500)`
  - `answer`: `@NotBlank @Size(max = 5000)`
- 错误语义：
  - 参数非法：`400`
  - 记录不存在：`404`

### 4.4 服务端实现要点

- `IndustryKnowledge` 继承 `BaseModel`，表名 `xy_industry_knowledge`。
- `IndustryKnowledgeRepository` 使用 `@TenantFiltering`，提供：
  - `findByTenantIdOrderByUpdatedTimeDesc(String tenantId)`
  - `findByIdAndTenantId(String id, String tenantId)`
- `IndustryKnowledgeService`：
  - 通过 `TenantContextAccessor.getRequiredTenantId()` 获取读租户。
  - 写操作通过 `tenantContextAccessor.withTenantId(tenantId, ...)` 包裹。
  - 创建/更新/删除记录审计日志，资源类型记为 `INDUSTRY_KNOWLEDGE`。
- `IndustryKnowledgeController`：
  - 返回 `HttpResponse<ApiResponse<T>>`
  - 显式映射 `400/404`

### 4.5 前端实现要点

- 新增 `industryKnowledgeService.ts`，维持与 `aiProductService.ts` 一致的请求风格：
  - 自动带 `Authorization`
  - 自动带 `X-Tenant-Id`
  - `401` 时清理登录态并跳转登录
- `AiSettingsView.tsx` 改造：
  - 用 `knowledgeList` 替换 `MOCK_KNOWLEDGE_DATA`
  - 新增 `knowledgeLoading`、`knowledgeError`
  - 页面挂载时拉取知识列表
  - 新建/编辑走 `createIndustryKnowledge` / `updateIndustryKnowledge`
  - 删除走 `deleteIndustryKnowledge`
  - 维持当前弹窗和表格交互，不改组件结构
  - 移除知识区块“导入”按钮和相关状态

## 5. 测试策略

- 服务端：
  - `IndustryKnowledgeServiceTest`
    - 列表
    - 详情不存在
    - 创建成功
    - 更新成功
    - 删除成功
    - 参数非法
  - `IndustryKnowledgeControllerTest`
    - list/detail/create/update/delete 状态码与响应包装
  - `IndustryKnowledgeControllerIntegrationTest`
    - 实际 HTTP 调用 create → list → update → detail → delete → detail(404)
- 前端：
  - `industryKnowledgeService.test.ts`
    - 成功解析列表
    - create/update/delete 请求方法与请求体
    - 服务端错误透传
    - 自动带租户和鉴权头
  - `AiSettingsView.test.tsx`
    - 加载知识列表
    - 新建知识
    - 编辑知识
    - 删除知识
    - 加载失败提示

## 6. 验收条件

- `cd apps/server && ./gradlew test` 退出码为 0。
- `pnpm turbo run lint --filter=web` 退出码为 0。
- `pnpm turbo run test --filter=web` 退出码为 0。
- `pnpm turbo run build --filter=web` 退出码为 0。
- 手工验证：
  - Q&A 列表能从后端加载。
  - 新建后列表立即出现新记录。
  - 编辑后列表立即反映变更。
  - 删除后列表立即移除记录。
  - 关闭页面并重新进入后，数据仍然存在。

## 7. 风险与遗留

- 当前不做导入后端，意味着知识区块只能逐条维护；这是刻意控范围，不是遗漏。
- 当前不做去重，若后续业务要求“同问题不能重复”，需要单独补唯一约束和冲突提示。
- 当前不持久化“行业信息”大文本区，后续如要保存，应单独定义配置存储方案，不与本次 Q&A CRUD 混做。

## 8. 执行计划

1. 新增技术文档并冻结 API / 数据模型。
2. 新增服务端 Flyway 迁移与 CRUD 模块测试。
3. 实现服务端 CRUD 并跑通 `./gradlew test`。
4. 新增前端行业知识服务与测试。
5. 改造 `AiSettingsView` 接入真实 CRUD，并移除知识导入入口。
6. 运行 web lint / test / build。
7. 执行代码审查，修复“需要修复”项。
8. 重复验证，直到没有“需要修复”项。

## 9. 任务执行记录

- [x] 技术文档已创建并评审
- [x] 服务端迁移与 CRUD 测试已补齐
- [x] 服务端 CRUD 已实现
- [x] 前端 service 与页面联调已完成
- [x] 自检命令全部通过
- [x] 审查问题已修复并复验通过

### 9.1 执行回填

- [TASK-DOC-DONE] 已先完成技术方案冻结，明确本次只覆盖 AiSettingsView 里的 Q&A / 行业知识最小 CRUD，不做导入、搜索、分页和行业信息持久化。
- [TASK-SERVER-DONE] 已新增 `xy_industry_knowledge` 表、`industryknowledge` 后端模块与 CRUD 测试。
- [TASK-WEB-DONE] 已新增 `industryKnowledgeService.ts`，并将 `AiSettingsView` 的行业知识区从本地 mock CRUD 切换为后端 CRUD。
- [TASK-VERIFY-DONE] 已执行并通过：`cd apps/server && ./gradlew test`、`pnpm turbo run lint --filter=web`、`pnpm turbo run test --filter=web`、`pnpm turbo run build --filter=web`。
- [REVIEW-FIX-DONE] 已根据复审意见补齐 `IndustryKnowledgeControllerIntegrationTest`，并回填文档执行记录，消除“文档承诺与代码不一致”的缺口。
- [SECURITY-CHECK-DONE] 已确认租户安全不是本次新增缺陷：统一 `TenantImpersonationFilter` 会校验认证主体租户与目标 `X-Tenant-Id` 的一致性，普通用户跨租户将被拒绝。
