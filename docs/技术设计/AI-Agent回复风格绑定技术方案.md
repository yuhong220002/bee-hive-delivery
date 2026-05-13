# AI-Agent 回复风格绑定技术方案

## 1. 目标与需求对齐

- **背景**：当前 AI Agent 的回复风格（如：简洁、专业、幽默等）通常硬编码在 Persona（人设）的提示词中。为了实现人设与回复风格的解耦，允许同一个 Agent 在不改变人设的前提下灵活切换回复风格，需要引入独立的回复风格（Reply Style）管理机制。
- **目标摘要**：
  1. 构建独立的 **AI-Agent 回复风格（Reply Style）** 管理能力。
  2. 实现 Agent 与 Reply Style 的绑定关系。
  3. 运行时动态拼装回复风格提示词。
- **设计原则**：
  - **解耦性**：回复风格独立于人设（Persona），绑定在 Agent 上。
  - **只读共享**：系统租户（SYSTEM）定义风格，业务租户仅可读取并绑定。
  - **非破坏性**：不影响现有 Agent 的正常运行，支持平滑迁移。
- **非目标摘要**：
  - 本期不做前端管理页面。
  - 本期不做回复风格的删除、分页搜索、批量操作。
  - 本期不做历史数据回填。
  - 本期不涉及模型参数（如 temperature, maxTokens）的迁移或重构。

## 2. 现状与复用点

### 2.1 现有模块
- `AiPersona`：定义人设提示词。
- `AiAgent`：定义 Agent 身份，目前已绑定 `personaId`。
- `AgentExecutionService`：负责运行时提示词拼装与模型调用。

### 2.2 提示词拼装基线
当前 `AgentExecutionService` 的提示词拼装顺序为：
`SYSTEM_RULES_PREFIX` → `PERSONA_PROMPT` → `TOOL_RULES` → `SYSTEM_RULES_SUFFIX` → `BUSINESS_CONTEXT`

## 3. 方案总览

- **一句话方案**：新增 `xy_ai_reply_style` 表存储风格提示词，在 `xy_ai_agent` 中增加 `reply_style_id` 字段；运行时按固定顺序拼装提示词，并提供显式解绑协议。
- **租户模型**：
  - **系统租户（SYSTEM）**：负责回复风格的创建、更新和状态管理。
  - **业务租户**：仅具有只读权限，可将 Agent 绑定到已启用的回复风格。
- **兼容性**：
  - `replyStyleId == null` 时保持旧行为。
  - 运行时若绑定的风格不存在，降级忽略并记录警告日志；`DISABLED` 状态仅用于管理端控制新绑定，不影响已绑定的运行时使用。

## 4. 详细设计

### 4.1 数据模型

#### 4.1.1 回复风格表（新增）

**职责**：定义回复风格的提示词模板。

```sql
表名: xy_ai_reply_style
继承: BaseModel (id, tenant_id, created_time, updated_time)

字段:
  style_code    VARCHAR(64)   NOT NULL           -- 风格编码
  style_name    VARCHAR(128)  NOT NULL           -- 显示名称
  style_prompt  TEXT          NOT NULL           -- 风格提示词（核心）
  category      VARCHAR(32)                    -- 共享 AiConfigCategory，当前仅支持 SYS_PRESET；本期先允许为空，不做历史回填
  status        VARCHAR(16)   NOT NULL DEFAULT 'ENABLED'  -- ENABLED / DISABLED
  description   VARCHAR(512)                     -- 描述

唯一约束: (tenant_id, style_code)
```

说明：`category` 与 persona 复用同一套共享枚举 `AiConfigCategory`，实现中按 `EnumType.STRING` 持久化为 `VARCHAR(32)`。当前仅启用 `SYS_PRESET`，用于标识系统预置回复风格。本期已补充正式 schema migration，为 `xy_ai_reply_style` 新增可空 `category` 列；但仍不提供历史数据 backfill script。

#### 4.1.2 Agent 表（改造）

**职责**：增加对回复风格的引用。

```sql
表名: xy_ai_agent

新增字段:
  reply_style_id  VARCHAR(36)   NULL  -- 关联 xy_ai_reply_style.id
```

### 4.2 API 契约

#### 4.2.1 回复风格管理（新增）

| API | 方法 | 路径 | 说明 |
|---|---|---|---|
| 创建风格 | POST | /api/v1/ai/reply-styles | 仅 system tenant 可写，Request 必填 `category` |
| 列表风格 | GET | /api/v1/ai/reply-styles | 所有租户可读，支持可选查询参数 `category`，不传时保持兼容返回全部可见风格 |
| 查询风格 | GET | /api/v1/ai/reply-styles/{id} | |
| 更新风格 | PUT | /api/v1/ai/reply-styles/{id} | 仅 system tenant，Request 可选更新 `category` |
| 切换状态 | PATCH | /api/v1/ai/reply-styles/{id}/status | 仅 system tenant |

- Create Request: `styleCode`、`styleName`、`stylePrompt`、`category` 必填。
- Update Request: `category` 为可选字段，不传表示保持原值，不支持通过 `null` 清空。
- Response: `AiReplyStyleResponse` 固定回显 `category`。
- List Query: `GET /api/v1/ai/reply-styles?category=SYS_PRESET` 用于只取系统预置风格，非法枚举值返回 400。

#### 4.2.2 Agent 管理变更（更新）

- **Create Agent** (`POST /api/v1/ai/agents`)：
  - Request 增加 `replyStyleId` (可选)。
- **Update Agent** (`PUT /api/v1/ai/agents/{id}`)：
  - Request 增加 `replyStyleId` (可选)。
  - Request 增加 `clearReplyStyle` (Boolean, 可选)：若为 `true`，则显式将 `reply_style_id` 置为 `null`。
- **Get/List Agent** (`GET /api/v1/ai/agents`)：
  - Response 增加 `replyStyleId`。

**解绑协议**：
由于 `PUT` 请求通常采用部分更新或忽略 null 值的策略，为了支持显式解绑，引入 `clearReplyStyle` 字段。当 `clearReplyStyle: true` 时，后端强制将 `reply_style_id` 设置为 `null`。

#### 4.2.3 前端调用约定

- `AiSettingsView` 在初始化回复风格下拉时，显式调用 `GET /api/v1/ai/reply-styles?category=SYS_PRESET`。
- 该页面仍保留现有仅展示 `ENABLED` 风格、空态、错误态与自定义兜底逻辑，不依赖额外自动迁移或运行时补数。

### 4.3 运行时逻辑

#### 4.3.1 提示词拼装顺序

`AgentExecutionService` 在构建 `SystemMessage` 时，必须遵守以下顺序：

1.  **SYSTEM_RULES_PREFIX** (包含 `<SYSTEM_RULES>` 标签)
2.  **PERSONA_PROMPT** (包含 `<PERSONA_PROMPT>` 标签)
3.  **REPLY_STYLE_PROMPT** (新增，包含 `<REPLY_STYLE_PROMPT>` 标签)
4.  **TOOL_RULES** (包含 `<TOOL_RULES>` 标签)
5.  **SYSTEM_RULES_SUFFIX** (包含 `</SYSTEM_RULES>` 标签)
6.  **BUSINESS_CONTEXT** (包含 `<BUSINESS_CONTEXT>` 标签)

**拼装示例**：
```xml
<REPLY_STYLE_PROMPT>
请使用简洁、专业的语气回复用户，避免冗长，直接给出核心答案。
</REPLY_STYLE_PROMPT>
```

#### 4.3.2 异常处理与降级

- **风格缺失**：若 `replyStyleId` 指向的记录不存在，记录 `WARN` 日志，继续执行，不拼装该部分提示词。
- **状态处理**：`DISABLED` 状态仅在管理端（如创建/更新 Agent 时的选择列表）起作用，防止新绑定；对于已经绑定的 Agent，运行时仍正常加载该风格提示词。
- **租户隔离**：业务租户尝试绑定不属于自己且不是 `SYSTEM` 租户的风格时，应抛出权限异常。

## 5. 验证方案

### 5.1 自动化静态校验
- 通过仓库内自动化文件读取/内容匹配校验 `xy_ai_reply_style` 表结构是否包含：`id/tenant_id/created_time/updated_time/style_code/style_name/style_prompt/category/status/description`。
- 通过仓库内自动化文件读取/内容匹配校验 `AiAgent` 相关 DTO 是否包含 `replyStyleId` 和 `clearReplyStyle`。
- 通过仓库内自动化文件读取/内容匹配校验回复风格文档已明确 `GET` 列表支持可选 `category` 参数，以及 create/update/response 契约都包含 `category`。

### 5.2 逻辑验证

- **自动化后端测试**：
  - 编写 `AiReplyStyleControllerTest` 验证风格的 CRUD 逻辑及租户隔离。
  - 编写 `AiAgentControllerTest` 验证 `replyStyleId` 的绑定与 `clearReplyStyle` 的解绑逻辑。
  - 编写 `AgentExecutionServiceTest` 验证提示词拼装顺序，确保 `REPLY_STYLE_PROMPT` 插入位置正确。
- **自动化集成/服务验证**：
  - 通过自动化测试覆盖 Agent 执行链路，验证在绑定不同风格时提示词拼装符合预期。
  - 通过自动化测试验证 `DISABLED` 状态下已绑定 Agent 的运行时回复风格注入不受影响。
  - 通过自动化测试验证 `replyStyleId` 缺失时仅在“风格不存在”场景下降级并记录告警，非该类运行时异常不得被静默吞掉。

## 6. 风险与注意事项

- **提示词冲突**：若 Persona 提示词与 Reply Style 提示词存在直接冲突，LLM 的表现取决于其自身的指令遵循能力。建议在文档中引导用户在 Persona 中减少风格描述。
- **性能影响**：增加了一次数据库查询（获取风格提示词），首版先以最小实现为主，不在本期范围内引入缓存优化。
- **上线前置条件**：本次已提供正式 schema migration（`V20260423_01__add_persona_reply_style_category.sql`）为 `xy_ai_reply_style` 增加可空 `category` 列；但仍不提供历史数据 backfill script。上线前仍需人工为现有历史回复风格补齐合法枚举值后，才能在真实环境中启用前端 `AiSettingsView` 的 `GET /api/v1/ai/reply-styles?category=SYS_PRESET` 查询并稳定读到记录。

## 7. 执行记录（文末，且仅追加）

> 说明：下表中的旧记录仅代表当时状态；当前关于 reply-style `category` 的有效结论以上文最新上线前置条件和最新执行记录为准——正式 schema migration 已补齐，但历史数据 backfill 仍需人工处理。

| 日期 | 任务/变更 | 测试/验证 | 遗留/风险 |
|---|---|---|---|
| 2026-04-23 | 同步 reply-style category 契约文档：补充 `AiConfigCategory` / `SYS_PRESET`、列表可选 `category` 过滤、create/update/response 契约与 `AiSettingsView` 显式查询约定 | 回读 `AiReplyStyle` entity、`AiReplyStyleController`、`AiReplyStyle*Request/Response` 与 `AiSettingsView` 当前实现；执行文档内容匹配检查 | 仍不提供 migration/backfill 脚本，上线前需人工加列并补齐历史数据 |
| 2026-04-23 | 跟进 reply-style category 发布策略变更：新增正式 schema migration，并将文档口径改为“migration 已有、backfill 仍无、上线前仍需人工补历史数据” | 回读 `db/migration` 命名风格与当前 reply-style category 文档；补充 `V20260423_01__add_persona_reply_style_category.sql` 后执行内容一致性检查 | 历史 reply style 数据仍需人工补齐 `category`，否则 `AiSettingsView` 的 `category=SYS_PRESET` 过滤读不到记录 |

## 8. 版本记录

> 说明：旧版本记录中的“非空列/人工加列”表述仅用于追溯设计演进，当前发布口径以最新版本记录和正文描述为准。

| 版本 | 日期 | 修改人 | 修改内容 |
|---|---|---|---|
| v1.0 | 2026-04-23 | AI | 初版：新增回复风格绑定技术方案 |
| v1.1 | 2026-04-23 | AI | 同步 reply-style category 契约：补充 `category` 非空列、可选列表过滤、create/update/response 契约与前端 `AiSettingsView` 启用前人工加列/补数前置条件 |
| v1.2 | 2026-04-23 | AI | 同步 reply-style category 发布策略：新增正式 schema migration，将 `category` 列口径修正为可空列，并保留“无 backfill、启用过滤前需人工补历史数据”前置条件 |
