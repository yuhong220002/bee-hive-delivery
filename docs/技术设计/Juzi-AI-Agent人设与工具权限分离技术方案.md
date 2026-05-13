# AI Agent 通用能力平台 + Juzi 通道接入技术方案

## 1. 目标与需求对齐

- 对应需求文档：（口头需求，暂无独立需求文档）
- 目标摘要：
  1. 构建 **通道无关的 AI Agent 通用能力层**：创建 agent、选择系统预设 persona（人设）、赋予 agent 工具调用权限，这些能力不绑定任何特定消息通道。
  2. 系统提供一组预设 persona（人设模板），租户创建 agent 时选一个默认 persona，并配置可调用工具白名单。
  3. **Juzi 作为第一个通道适配器接入**：Juzi 回调进入目标租户后，用 `tenantId + botId` 找到对应句子账号绑定和 agent，用该 agent 的 persona + 工具权限调模型回复。`token` 仅作为共享访问凭证，不再承担账号身份或跨租户路由语义。后续还会接入网页聊天等通道，但本期只实现 Juzi 通道。
- 设计原则：
  - **Agent 平台层通道无关**：Persona / Agent / ToolGrant / ToolDefinition 全部归属 `aimodel` 模块，不依赖任何通道概念。
  - **通道绑定选择 agent + 模型**：每个通道（Juzi、未来的 Web Chat）负责"外部入口 → agentId + providerCode/modelCode"的路由绑定，决定使用哪个 agent 以及调用哪个供应商的哪个模型。
  - **Agent 选择 persona + 工具**：Agent 决定"怎么说话"（persona）和"能做什么"（tool grants），这些不由通道绑定决定。
  - **Provider/Model 由通道绑定驱动**：运行时通过通道绑定指定的 providerCode + modelCode 查找该租户的 ProviderAuth，再发起 LLM 调用。同一个 agent 在不同通道/绑定可以使用不同的模型。
- 非目标摘要：
  - 本期不做工具的真实执行链路（tool call → function execution → result feedback），只做工具授权模型和数据结构。
  - 本期不做数据迁移/回填/灰度切流；旧绑定数据在切换前由人工重新配置。
  - 本期不做前端管理页面改造。
  - 本期不做 Web Chat 等其他通道接入，只做 Juzi 通道。

## 2. 现状与复用点

### 2.1 按当前业务语义校正后的运行时主链

```
Juzi callback POST /chatly/callback/message
  → 上游网关/适配层补齐 X-Tenant-Id（server 端不再用 token 反查租户）
  → MessageCallbackController.messageCallback()
  → 从 Header 取 tenantId；从 payload 取 botId + token
→ JuziWecomAccountBindingService.resolveBinding(tenantId, botId)
    → 查 xy_juzi_wecom_account_binding(tenant_id, im_bot_id) → 得到账号绑定 + shared token
  → TenantContextAccessor.withTenantId(tenantId, ...)
  → 落消息事件、归一化会话、构建会话键
  → JuziReplyGateway.generateReply(ReplyRequest)
    → InternalAiJuziReplyGateway.resolveAgentConfig(tenantId, botId)
      → 查 xy_juzi_wecom_account_binding(tenant_id, im_bot_id) → 得到 juziBindingId
      → 用 juziBindingId 查 xy_juzi_agent_binding（ENABLED）
        → 得到 agentId + providerCode + modelCode
      → AgentExecutionService.execute(...)
        → AiAgent / Persona / ToolGrant 解析运行时上下文
    → JuziMessageService.sendMessage(chatId, reply, token) 回发
```

### 2.2 按校正语义重述的领域对象清单

| 对象 | 表名 | 运行时是否被消费 | 当前职责 |
|---|---|---|---|
| JuziWecomAccountBinding | xy_juzi_wecom_account_binding | **是** — 账号绑定核心 | `tenantId + botId` → 句子企微账号绑定；token 为共享凭证字段 |
| JuziAgentBinding | xy_juzi_agent_binding | **是** — 绑定解析核心 | juziBindingId → agentId + providerCode + modelCode |
| AiAgentVersion | xy_ai_agent_version | **是** — prompt 参数来源 | systemPrompt / temperature / maxTokens / maxHistoryMessages |
| AiAgent | xy_ai_agent | **否** — 运行时未读取 | 概念容器，存 presetId / currentVersionId，但主链不用 |
| AiAgentPreset | xy_ai_agent_preset | **否** — 运行时未读取 | 系统级预设模板，字段与 AiAgentVersion 重复 |
| JuziBot | xy_juzi_bot | **间接** — 自动探测 | 句子外部机器人账号元数据 |
| AiModel | xy_ai_model | **是** — 内存快照 | 模型目录（含 toolCall 布尔字段，但未消费） |
| AiProvider / AiProviderAuth | xy_ai_provider / xy_ai_provider_auth | **是** — 内存快照 | LLM 供应商 + 凭证 |

### 2.3 核心问题

1. **persona 与执行身份混在一起**：`JuziAgentBinding` 直接绑 `agentVersionId`，而 `AiAgentVersion` 同时承载了"人设参数"和"agent 版本快照"两层含义。
2. **工具权限完全缺失**：`AiModel.toolCall` 只是元数据布尔字段，系统里没有 tool registry / tool grant / tool execution 任何一层。
3. **AiAgent 是空壳**：有 entity + service，没有 controller，也没有运行时读取；`presetId` 和 `currentVersionId` 两个字段只写不读。
4. **AiAgentPreset 与 AiAgentVersion 字段重复**：两者都有 systemPrompt / temperature / maxTokens / maxHistoryMessages，但 preset 从未进入运行时。
5. **modelCode 挂错位置**：它应该由通道绑定（JuziAgentBinding）决定，而不是挂在 agent 执行身份上；同时 persona 应归属 agent 而不是通道绑定。
6. **agent 配置解析与 Juzi 通道耦合**：`InternalAiJuziReplyGateway.resolveAgentConfig()` 把 agent/版本解析逻辑写死在 Juzi 网关内部，后续接入 Web Chat 等通道时无法复用。

### 2.4 可复用能力

- `JuziWecomAccountBinding` 表与管理接口：承载句子企微账号绑定，物理表名已统一为 `xy_juzi_wecom_account_binding`，身份语义收敛为 `tenantId + botId`。
- `MessageCallbackController`：消息解析和归一化逻辑可复用，但租户解析必须去掉 `token -> tenant` 反查。
- `AiInvokeService` + `AiModelResolverService` + `AiConfigRegistry`：模型调用中枢可直接复用。
- `JuziMessageService`：出站发送逻辑可直接复用。
- `JuziReplyGateway` SPI：接口定义可保留，只需改 `InternalAiJuziReplyGateway` 内部实现。

## 3. 方案总览

- 一句话方案：**构建通道无关的 AI Agent 通用能力层（Persona + Agent + ToolGrant），各消息通道做"入口 → agentId + providerCode/modelCode"的绑定；运行时由通道绑定决定调用哪个模型，由 agent 决定使用哪个 persona 和工具权限；Juzi 作为首个通道适配器接入。**
- 架构分层：
  ```
  ┌─────────────────────────────────────────────────────────┐
  │  通道适配层（Channel Adapter）                            │
  │  ┌─────────────┐  ┌──────────────┐  ┌──────────────┐   │
  │  │ Juzi 通道    │  │ Web Chat     │  │ 其他通道...    │   │
  │  │ (本期实现)    │  │ (后续接入)    │  │              │   │
  │  └──────┬──────┘  └──────┬───────┘  └──────┬───────┘   │
  │         │                │                  │           │
  │         ▼                ▼                  ▼           │
  │  ┌──────────────────────────────────────────────────┐   │
  │  │  agentId + providerCode + modelCode                │   │
  │  └──────────────────────┬───────────────────────────┘   │
  └─────────────────────────┼───────────────────────────────┘
                            ▼
  ┌─────────────────────────────────────────────────────────┐
  │  AI Agent 通用能力层（aimodel 模块）                      │
  │                                                         │
  │  AgentExecutionService.execute(agentId, modelCode, ...)   │
  │    → 解析 Agent → personaId + tool grants                │
  │    → 解析 Persona（systemPrompt, temperature, ...）      │
  │    → 解析 AgentToolGrant[]（allowedTools，预留）          │
  │    → 调用 AiInvokeService                               │
  │    → 返回 AgentReplyResult                              │
  └─────────────────────────────────────────────────────────┘
  ```
- 影响面：
  - `aimodel` 模块：agent 实体改造 + 新增 persona / tool grant / tool definition + **新增 AgentExecutionService 通用执行服务**
  - `juzi` 模块：binding 实体改造（新增 providerCode/modelCode，移除 personaId）+ gateway 改为调用通用执行服务
  - 数据库：4 张表改动（2 改 + 2 新增）+ 若干字段清理
  - 前端：本期不改，后续单独出前端改造方案
- 关键取舍：
  - 选择新增 `Persona` 实体而不是复用 `AiAgentVersion`，因为 version 带 `agentId + versionNumber` 语义，不适合做跨 agent 可复用的人设模板。
  - 选择在 `AiAgent` 上挂 `personaId` 而不是放在通道 binding 上，因为人设属于 agent 自身能力定义，不是通道路由配置。
  - 选择在通道 binding（`JuziAgentBinding`）上挂 `providerCode` + `modelCode`，因为同一个 agent 在不同通道/账号可以使用不同的模型供应商。
  - 通道 binding 不可覆盖 agent 的 persona 和工具权限边界。
  - 新增 `AgentExecutionService` 作为通道无关的通用执行入口，任何通道只需传入 agentId 即可获得完整的 agent 运行时上下文；这样后续接入 Web Chat 时不需要重新实现 agent 解析逻辑。
  - 工具执行链路本期不做，只建模型；后面接 LangChain4j `@Tool` 时再扩展。

## 4. 详细设计

### 4.0 模块边界

```
aimodel 模块（通道无关，通用 AI Agent 平台能力）
├── entity:   Persona, AiAgent, AgentToolGrant, ToolDefinition
├── service:  PersonaService, AiAgentService, AgentToolGrantService, ToolDefinitionService
├── service:  AgentExecutionService  ← 新增，通用执行入口
├── controller: /api/v1/ai/personas, /api/v1/ai/agents, /api/v1/ai/tools, ...
└── 不依赖任何 juzi / wechat / webchat 概念

juzi 模块（Juzi 通道适配器）
├── entity:   JuziAgentBinding（通道级绑定，只存 Juzi 账号绑定→agent 映射）
├── service:  JuziAgentBindingService, InternalAiJuziReplyGateway
├── controller: /api/v1/juzi/agent-bindings
└── 依赖 aimodel 模块的 AgentExecutionService

未来 webchat 模块（示意，本期不实现）
├── entity:   WebChatAgentBinding（session→agent 映射）
├── service:  WebChatReplyService
└── 同样依赖 aimodel 模块的 AgentExecutionService
```

### 4.1 新领域模型

#### 4.1.1 Persona（新增，归属 aimodel 模块）

**职责：定义"怎么说话"——回复策略模板。通道无关。**

- 系统级资产（tenant_id = SYSTEM），所有租户可选用。
- 不包含模型选择、不包含工具权限。
- 可版本化（后续扩展），当前先做单版本。

```
表名: xy_ai_persona
继承: BaseModel (id, tenant_id, created_time, updated_time)

字段:
  persona_code    VARCHAR(64)   NOT NULL UNIQUE   -- 唯一编码
  persona_name    VARCHAR(128)  NOT NULL           -- 显示名称
  system_prompt   TEXT                             -- 系统提示词
  temperature     DECIMAL(3,2)                     -- 温度参数
  max_tokens      INTEGER                          -- 最大输出 token
  max_history_messages INTEGER                     -- 最大历史消息数
  category        VARCHAR(32)                    -- 共享 AiConfigCategory，当前仅支持 SYS_PRESET；本期先允许为空，不做历史回填
  status          VARCHAR(16)   NOT NULL DEFAULT 'ENABLED'  -- ENABLED / DISABLED
  description     VARCHAR(512)                     -- 描述
```

说明：`category` 在实现中使用共享枚举 `AiConfigCategory`，通过 `@Enumerated(EnumType.STRING)` 持久化到 `VARCHAR(32)` 列。当前首个枚举值为 `SYS_PRESET`，表示系统预置 persona，可被前端设置页和租户侧只读列表安全复用。本期已补充正式 schema migration，为 `xy_ai_persona` 新增可空 `category` 列；但仍不提供历史数据 backfill script。

#### 4.1.2 Agent（改造现有 xy_ai_agent，归属 aimodel 模块）

**职责：定义"谁在执行"——执行身份 + 人设 + 工具权限。通道无关。**

- 租户级资产。
- Agent 选择使用哪个 persona（决定"怎么说话"）和哪些工具（决定"能做什么"）。
- Agent 不决定使用哪个模型——模型由通道绑定决定。

```
表名: xy_ai_agent（现有表，字段改造）

保留字段:
  agent_code      VARCHAR(64)   NOT NULL           -- 唯一编码（租户内）
  agent_name      VARCHAR(128)  NOT NULL           -- 显示名称
  status          VARCHAR(16)   NOT NULL DEFAULT 'ENABLED'
  description     VARCHAR(512)

新增字段:
  persona_id      VARCHAR(36)   NOT NULL           -- Persona，关联 xy_ai_persona.id

删除字段:
  model_code      -- 删除，模型选择归属通道绑定层
  preset_id       -- 删除，概念已被 persona_id 替代
  current_version_id  -- 删除，运行时从未读取
```

#### 4.1.3 AgentToolGrant（新增，归属 aimodel 模块）

**职责：定义"能做什么"——agent 级工具白名单。通道无关。**

- 默认拒绝，显式授权。
- 工具权限只跟 agent 走，不跟通道走；通道 binding 不可覆盖工具权限。
- 本期只建模型结构，不接执行链。

```
表名: xy_ai_agent_tool_grant
继承: BaseModel

字段:
  agent_id        VARCHAR(36)   NOT NULL           -- 关联 AiAgent.id
  tool_code       VARCHAR(64)   NOT NULL           -- 工具编码
  status          VARCHAR(16)   NOT NULL DEFAULT 'ENABLED'
  constraints     TEXT                             -- 可选，JSON 格式约束条件
  description     VARCHAR(512)

唯一约束: (tenant_id, agent_id, tool_code)
索引: agent_id, tool_code, status
```

#### 4.1.4 ToolDefinition（新增，归属 aimodel 模块，可选，建议本期一起做）

**职责：系统工具目录。通道无关。**

```
表名: xy_ai_tool_definition
继承: BaseModel

字段:
  tool_code       VARCHAR(64)   NOT NULL UNIQUE    -- 工具编码
  tool_name       VARCHAR(128)  NOT NULL           -- 显示名称
  risk_level      VARCHAR(16)   NOT NULL DEFAULT 'LOW'  -- LOW / MEDIUM / HIGH
  side_effect     BOOLEAN       NOT NULL DEFAULT false
  input_schema    TEXT                             -- JSON Schema
  status          VARCHAR(16)   NOT NULL DEFAULT 'ENABLED'
  description     VARCHAR(512)
```

#### 4.1.5 JuziAgentBinding（改造现有 xy_juzi_agent_binding，归属 juzi 模块）

**职责：Juzi 通道级绑定——"哪个 Juzi 账号绑定绑到哪个 agent，使用哪个供应商的哪个模型"。**

- 这是通道适配器层，做"外部入口 → agentId + providerCode/modelCode"的映射。
- 通道绑定决定使用哪个模型；agent 决定使用哪个 persona 和工具权限。
- 不可覆盖 agent 的 persona 和工具授权边界。

```
表名: xy_juzi_agent_binding（现有表，字段改造）

保留字段:
  juzi_binding_id   VARCHAR(36)  NOT NULL          -- 关联 JuziWecomAccountBinding.id
  agent_id          VARCHAR(36)  NOT NULL          -- 关联 AiAgent.id
  status            VARCHAR(16)  NOT NULL DEFAULT 'ENABLED'
  description       VARCHAR(512)

新增字段:
  provider_code     VARCHAR(64)  NOT NULL          -- 供应商编码，关联 xy_ai_provider.provider_code
  model_code        VARCHAR(128) NOT NULL          -- 模型编码，关联 xy_ai_model.model_code

删除字段:
  persona_id        -- 删除，persona 归属 Agent，不由通道绑定决定
```

说明：当前实现与数据库物理列名已统一为 `juzi_binding_id`，不再保留历史 `token_binding_id` 命名。

#### 4.1.6 AgentExecutionService（新增，归属 aimodel 模块）

**职责：通道无关的 agent 运行时执行入口。任何通道都通过调用此服务来执行 agent 回复。**

```java
// 位置: com.xiaoyi.aimodel.service.AgentExecutionService

public record AgentExecutionRequest(
    String tenantId,
    String agentId,
    String modelCode,            // 由通道绑定指定，必填
    String conversationId,
    String userMessage,
    String businessContext,      // 可选
    List<Map<String, String>> messageHistory  // 已格式化的历史消息
) {}

public record AgentExecutionResult(
    Status status,
    List<String> replies,
    String agentId,
    String personaId,            // 实际使用的 personaId（用于审计）
    String modelCode,
    String message
) {}

// 核心方法
AgentExecutionResult execute(AgentExecutionRequest request);
```

内部流程：
1. 用 `agentId` 查 `AiAgent` → 拿到 `personaId`
2. 用 `personaId` 查 `Persona` → 拿到 `systemPrompt / temperature / maxTokens / maxHistoryMessages`
3. 用 `agentId` 查 `AgentToolGrant[]` → 拿到 `allowedToolCodes`（预留）
4. 用 `request.modelCode`（由通道绑定传入）构建结构化消息：
   - `SystemMessage`：systemPrompt + 工具硬规则 + 业务上下文
   - 历史消息：按角色转为 `UserMessage/AiMessage`，敏感工具产物先脱敏
   - 当前用户输入：最后一条 `UserMessage`
   → 调 `AiInvokeService.invokeMessages()`
5. 返回 `AgentExecutionResult`

**关键设计点：**
- 此服务不感知消息从哪个通道来，也不负责回发消息。回发由各通道适配器自己完成。
- `modelCode` 由调用方（通道适配器）传入，不从 agent 上读取。同一个 agent 在不同绑定中可使用不同模型。

### 4.2 新运行时链路

```
Juzi callback POST /chatly/callback/message
  → MessageCallbackController（不变）
  → Header 提供 tenantId；payload 提供 botId + token
  → JuziWecomAccountBindingService.resolveBinding(tenantId, botId)
  → TenantContextAccessor.withTenantId(tenantId, ...)（不变）
  → 落消息事件、归一化会话（不变）
  → JuziReplyGateway.generateReply(ReplyRequest)
    → InternalAiJuziReplyGateway（Juzi 通道适配器层）
      ┌─ 通道适配器职责（Juzi 特有）──────────────────────────────┐
      │ ① tenantId + botId → juziBindingId                        │
      │ ② juziBindingId → JuziAgentBinding                        │
      │    → agentId + providerCode + modelCode                    │
      └─────────────────────────┬──────────────────────────────────┘
                                ▼
      ┌─ 通用能力层（aimodel，通道无关）────────────────────────────┐
      │ AgentExecutionService.execute(                             │
      │   tenantId, agentId, modelCode,                            │
      │   conversationId, userMessage, businessContext, history     │
      │ )                                                          │
      │   → agentId → AiAgent → personaId                         │
      │   → personaId → Persona → systemPrompt/temperature/...    │
      │   → agentId → AgentToolGrant[] → allowedToolCodes（预留）   │
      │   → 构建结构化消息 + 调 AiInvokeService(modelCode)         │
      │   → 返回 AgentExecutionResult                              │
      └─────────────────────────┬──────────────────────────────────┘
                                ▼
      ┌─ 通道适配器职责（Juzi 特有）──────────────────────────────┐
      │ ③ JuziMessageService.sendMessage(chatId, reply, juziToken) │
      └────────────────────────────────────────────────────────────┘
```

**未来 Web Chat 通道接入时的链路（示意，本期不实现）**：
```
WebSocket message
  → WebChatHandler
    → 解析 session → agentId + modelCode
    → AgentExecutionService.execute(...)  ← 复用同一个通用服务
    → WebSocket.send(reply)
```

### 4.3 API 契约

#### 4.3.1 Persona 管理（新增）

| API | 方法 | 路径 | 说明 |
|---|---|---|---|
| 创建 Persona | POST | /api/v1/ai/personas | 仅 system tenant 可写，Request 必填 `category` |
| 列表 Persona | GET | /api/v1/ai/personas | 所有租户可读，支持可选查询参数 `category`，不传时保持兼容返回全部系统 persona |
| 查询 Persona | GET | /api/v1/ai/personas/{personaId} | |
| 更新 Persona | PUT | /api/v1/ai/personas/{personaId} | 仅 system tenant，Request 可选更新 `category` |
| 切换状态 | PATCH | /api/v1/ai/personas/{personaId}/status | 仅 system tenant |

- Create Request: `personaCode`、`personaName`、`category` 必填，`category` 取值来自共享枚举 `AiConfigCategory`。
- Update Request: `category` 为可选字段，不传表示保持原值。
- Response: `AiPersonaResponse` 固定回显 `category`。
- List Query: `GET /api/v1/ai/personas?category=SYS_PRESET` 用于只取系统预置 persona，非法枚举值返回 400。

#### 4.3.2 Agent 管理（改造，补 controller）

| API | 方法 | 路径 | 说明 |
|---|---|---|---|
| 创建 Agent | POST | /api/v1/ai/agents | 租户级，必填 personaId |
| 列表 Agent | GET | /api/v1/ai/agents | 租户级 |
| 查询 Agent | GET | /api/v1/ai/agents/{agentId} | |
| 更新 Agent | PUT | /api/v1/ai/agents/{agentId} | 可更新 personaId / agentName / description |
| 切换状态 | PATCH | /api/v1/ai/agents/{agentId}/status | |

#### 4.3.3 AgentToolGrant 管理（新增）

| API | 方法 | 路径 | 说明 |
|---|---|---|---|
| 设置授权 | PUT | /api/v1/ai/agents/{agentId}/tool-grants | 批量设置 |
| 查询授权 | GET | /api/v1/ai/agents/{agentId}/tool-grants | |
| 删除授权 | DELETE | /api/v1/ai/agents/{agentId}/tool-grants/{toolCode} | |

#### 4.3.4 ToolDefinition 管理（新增）

| API | 方法 | 路径 | 说明 |
|---|---|---|---|
| 创建工具定义 | POST | /api/v1/ai/tools | 仅 system tenant |
| 列表工具定义 | GET | /api/v1/ai/tools | |
| 切换状态 | PATCH | /api/v1/ai/tools/{toolCode}/status | |

#### 4.3.5 JuziAgentBinding（改造）

| API | 方法 | 路径 | 说明 |
|---|---|---|---|
| 列表绑定 | GET | /api/v1/juzi/agent-bindings | 不变 |
| 创建/更新绑定 | PUT | /api/v1/juzi/agent-bindings/{bindingId} | 入参：agentId（必填）+ providerCode（必填）+ modelCode（必填）；`bindingId` 表示句子账号绑定 ID |
| 切换状态 | PATCH | /api/v1/juzi/agent-bindings/{bindingId}/status | 不变 |
| 删除绑定 | DELETE | /api/v1/juzi/agent-bindings/{bindingId} | 不变 |

### 4.4 安全/权限/审计

- 鉴权方式：现有 Micronaut Security JWT 不变；但 callback 业务侧不再承担 `token -> tenant` 跨租户路由。若 Juzi 原始回调不能直接带 `X-Tenant-Id`，必须由上游网关/转发层补齐后再进入业务服务。
- 权限校验点：
  - Persona 写操作：要求 system tenant。
  - ToolDefinition 写操作：要求 system tenant。
  - Agent / AgentToolGrant / JuziAgentBinding：要求当前租户匹配。
  - **persona 不能授予工具权限**：这是硬约束，persona 实体上不会有任何 tool 相关字段。
  - **通道绑定不能覆盖 persona**：persona 只由 agent 决定，通道绑定只决定 agent + model。
- 审计记录：
  - 所有 agent/persona/binding/grant 的增删改走现有 `AuditService.record()`。
  - 运行时每次回复至少日志记录 `agentId + personaId + providerCode + modelCode + toolPolicySnapshot`（本期在日志层做，后续可建 execution log 表）。

### 4.5 可靠性

- 幂等策略：callback 消息幂等（现有 `external_message_id` 去重不变）。
- 重试策略：Juzi 回调超时重试（外部行为，系统侧幂等应对不变）。
- 降级/兜底：
  - 如果 `agentId` 对应的 agent 不存在或 DISABLED → 抛异常，发 fallback 消息。
  - 如果 `personaId` 对应的 persona 不存在或 DISABLED → 用 `InternalAiProperties` 默认值降级。
  - 如果 `modelCode` 在快照里不存在 → 现有 `AiInvokeException(MODEL_NOT_FOUND)` 不变。

### 4.6 可观测性

- 日志：`InternalAiJuziReplyGateway` 已有结构化日志，新增 `agentId={}` `personaId={}` 字段。
- 指标：
  - 保留现有 `juzi_agent_binding_missing_total` / `juzi_agent_version_missing_total`。
  - 新增 `juzi_persona_missing_total` / `juzi_agent_disabled_total`。
- 告警：现有告警策略不变。

## 5. 上线策略

- 灰度/开关：无需灰度开关。一次性彻底修正数据模型关系，不保留兼容层。
- 回滚：
  - 如需回滚，恢复 `JuziAgentBinding` 旧字段 + `AiAgent` 旧字段 + `InternalAiJuziReplyGateway` 旧解析逻辑。
  - 不做数据迁移/回填，旧绑定数据在部署前由人工重新配置。
- Persona `category` 上线前置条件：本次已提供正式 schema migration（`V20260423_01__add_persona_reply_style_category.sql`）为 `xy_ai_persona` 增加可空 `category` 列；但仍不提供历史数据 backfill script。上线前仍需人工为现有历史 persona 补齐合法枚举值后，才能在真实环境中启用前端 `AiSettingsView` 的 `GET /api/v1/ai/personas?category=SYS_PRESET` 查询并稳定读到记录。

## 6. 任务拆解（仅追加）

> 以下任务基于当前代码现状（2026-04-03 快照）生成。Persona / ToolDefinition / AgentToolGrant / AiAgentVersion / AiAgentPreset / AgentExecutionService 已存在且已有 CRUD。本次核心变更除了**修正 model/persona 归属关系**外，还要求统一 Juzi 账号绑定语义：`tenantId + botId` 才是绑定查找键，`token` 仅为可重复共享凭证，不再作为租户路由键或账号身份键。

### TASK-1：AiAgent 实体去除 modelCode

**目标**：Agent 不再决定模型，只选择 persona + 工具。

- [ ] `AiAgent` entity 删除 `model_code` 字段
- [ ] `AiAgentService` 的 `CreateCommand` / `UpdateCommand` 移除 `modelCode` 参数，创建/更新时不再校验 model 存在性
- [ ] `AiAgentController` 的 create/update DTO 移除 `modelCode`
- [ ] `AiAgentResponse` DTO 移除 `modelCode`
- [ ] 编写 DDL: `ALTER TABLE xy_ai_agent DROP COLUMN model_code`
- [ ] 更新现有 `AiAgentService` 单元测试：移除 modelCode 相关断言
- [ ] 验证：`./gradlew test` 通过

### TASK-2：JuziAgentBinding 新增 providerCode + modelCode，删除 personaId

**目标**：通道绑定决定使用哪个 agent + 哪个 provider/model；不再覆盖 persona。

- [ ] `JuziAgentBinding` entity 新增 `provider_code`（VARCHAR(64) NOT NULL）字段
- [ ] `JuziAgentBinding` entity 新增 `model_code`（VARCHAR(128) NOT NULL）字段
- [ ] `JuziAgentBinding` entity 删除 `persona_id` 字段
- [ ] 编写 DDL: `ALTER TABLE xy_juzi_agent_binding ADD COLUMN provider_code ..., ADD COLUMN model_code ..., DROP COLUMN persona_id`
- [ ] `JuziAgentBindingUpsertRequest` DTO 新增 `providerCode`（@NotBlank）+ `modelCode`（@NotBlank），移除 `personaId`
- [ ] `JuziAgentBindingResponse` DTO 新增 `providerCode` + `modelCode`，移除 `personaId`
- [ ] `JuziAgentBindingService.createOrUpdate()` 校验逻辑：agent 存在 + provider 存在 + model 存在
- [ ] `JuziAgentBindingService.createOrUpdate()` 不再校验 persona 存在性（交给 agent）
- [ ] 更新现有 `JuziAgentBindingService` 相关测试
- [ ] 验证：`./gradlew test` 通过

### TASK-3：改造 AgentExecutionService 接受外部传入 modelCode

**目标**：执行服务的 modelCode 由调用方（通道适配器）传入，不从 agent 上读取。

- [ ] `AgentExecutionRequest` record 移除 `personaIdOverride` 字段，新增 `modelCode`（String, 必填）
- [ ] `AgentExecutionService.execute()` 内部流程改为：
  1. `agentId` → `AiAgent` → 取 `personaId`（不再取 modelCode）
  2. `personaId` → `Persona` → 取 systemPrompt / temperature / maxTokens / maxHistoryMessages
  3. 用 `request.modelCode()`（外部传入）调 `AiInvokeService.invoke()`
- [ ] 结构化日志更新：记录 `agentId + personaId + modelCode`（modelCode 来自 request）
- [ ] 更新现有 `AgentExecutionService` 单元测试
- [ ] 验证：`./gradlew test` 通过

### TASK-4：改造 InternalAiJuziReplyGateway

**目标**：Juzi 通道适配层基于 `tenantId + botId` 找到账号绑定，再从 binding 取 agentId + providerCode + modelCode，传给 AgentExecutionService。

- [ ] `resolveAgentRoute()` 返回值从 `AgentRoute(agentId, personaIdOverride)` 改为 `AgentRoute(agentId, providerCode, modelCode)`
- [ ] `resolveAgentRoute()` 的查找键从 `juziToken` 改为 `tenantId + botId`
- [ ] 从 `JuziAgentBinding` 读取 `getProviderCode()` + `getModelCode()` 传入
- [ ] 构建 `AgentExecutionRequest` 时用 binding 的 `modelCode`，不再传 `personaIdOverride`
- [ ] 保留 Juzi 特有逻辑：出站回发 `JuziMessageService.sendMessage()` 不变
- [ ] 更新 `InternalAiJuziReplyGateway` 相关测试
- [ ] 验证：`./gradlew test` 通过

### TASK-5：清理旧概念与字段

**目标**：删除不再有运行时依赖的旧实体和字段，确保无遗留。

- [ ] 确认 `AiAgentVersion` 无运行时读取（旧路径已在 TASK-4 移除），删除 `AiAgentVersion` entity / repository / service / controller / DTO 及相关测试
- [ ] 确认 `AiAgentPreset` 无运行时读取，删除 `AiAgentPreset` entity / repository / service / controller / DTO 及相关测试
- [ ] 编写 DDL: `DROP TABLE xy_ai_agent_version`, `DROP TABLE xy_ai_agent_preset`
- [ ] 全量回归测试：`./gradlew test` 通过

### 执行顺序约束

```
TASK-1 ──┐
          ├──→ TASK-3 ──→ TASK-4 ──→ TASK-5
TASK-2 ──┘
```

- TASK-1（Agent 去 modelCode）和 TASK-2（Binding 加 providerCode/modelCode）可并行
- TASK-3（AgentExecutionService 改造）依赖 TASK-1 + TASK-2
- TASK-4（Gateway 改造）依赖 TASK-2 + TASK-3
- TASK-5（清理旧概念）在全链路跑通后执行

## 7. 测试策略与用例

### 最小测试集

1. Agent CRUD：创建时必填 personaId，不含 modelCode；persona 存在性校验
2. JuziAgentBinding CRUD：创建时必填 agentId + providerCode + modelCode；provider/model 存在性校验
3. AgentExecutionService 单元测试：正常执行（modelCode 由外部传入）/ agent 不存在 / persona 降级
4. 回调全链路：callback（tenantId 由 Header 提供）→ `tenantId + botId` 查绑定 → Juzi 适配（取 binding 的 providerCode + modelCode）→ AgentExecutionService → 回发

### 关键边界用例

- binding 存在但 agent 已 DISABLED → 应报错 + fallback 消息
- binding 存在但 persona 已 DISABLED → 应降级到默认 prompt
- binding 不存在 → 现有行为：抛 IllegalStateException
- binding 的 modelCode 在快照里不存在 → AiInvokeException(MODEL_NOT_FOUND)
- binding 的 providerCode 对应的 provider 已 DISABLED → AiInvokeException(PROVIDER_DISABLED)
- binding 的 providerCode 对应的 providerAuth 不存在 → AiInvokeException(PROVIDER_AUTH_MISSING)
- 同一 juziBindingId 重复 upsert → 幂等更新
- AgentExecutionService 调用时 agentId 为空 → 应抛 IllegalArgumentException
- AgentExecutionService 调用时 modelCode 为空 → 应抛 IllegalArgumentException

### 并发/上下文传播

- callback 消息并发去重（现有 RequestStatusService 不变）
- tenant 上下文在 `withTenantId` 后正确传播到新 service 调用

### 审计/安全

- persona 写操作非 system tenant → 403
- agent tool grant 跨租户访问 → 查询结果为空（@TenantFiltering）

### 验证步骤

```bash
cd apps/server && ./gradlew test
```

## 8. 风险与未决项

- [RISK] 现有 `xy_juzi_agent_binding` 数据需在部署前人工重新配置（补填 provider_code + model_code）。不做数据迁移。
- [RISK] Persona `category` 已通过正式 migration 新增为可空列，但本次仍不附带历史数据 backfill script。若未先人工补齐历史数据，前端 `AiSettingsView` 启用 `category=SYS_PRESET` 过滤后会直接暴露数据不完整问题。
- [RISK] `AiAgent` 删除 `model_code` 后，现有数据库该列数据丢失。这是预期行为——模型选择已转移到通道绑定层。
- [RISK] `AiAgentVersion` / `AiAgentPreset` 删除后，如有前端页面直接请求相关 API 会返回 404。需确认前端无依赖后再执行 TASK-5。
- [OPEN] 工具执行链路（model tool_call → function execution → result feedback）的详细设计待后续单独出技术方案。
- [OPEN] 前端管理页面改造方案待后续对齐。
- [OPEN] Persona 是否需要版本化（每次修改 prompt 保留历史快照）？当前方案先不做，后续按需扩展。
- [OPEN] 是否需要 RunExecutionLog 表做运行时审计快照？当前方案先用结构化日志，后续按需建表。

## 9. 执行记录（文末，且仅追加）

> 说明：下表中的旧记录仅代表当时状态；当前关于 persona `category` 的有效结论以上文最新上线策略、风险说明和最新执行记录为准——正式 schema migration 已补齐，但历史数据 backfill 仍需人工处理。

| 日期 | 任务/变更 | 测试/验证 | 遗留/风险 |
|---|---|---|---|
| 2026-04-08 | 修正文档中的 Juzi 绑定语义：`tenantId + botId` 才是账号查询键，`token` 降级为共享凭证；同步下线 `token -> tenant` 路由描述 | 回读当前 `juzi` 模块代码、边界清单与相关技术文档 | 代码尚未落地，需按新边界继续实施 |
| 2026-04-09 | 同步物理表重命名：`xy_juzi_token_binding` 已改为 `xy_juzi_wecom_account_binding`，并回填本文所有运行时链路与对象清单表述 | 回读 `JuziWecomAccountBinding` 实体、Repository 原生 SQL、线上 PostgreSQL 表/索引/约束；`cd apps/server && ./gradlew test` 通过 | 其余技术文档若仍引用旧表名，需继续同步 |
| 2026-04-09 | 完成 Juzi 绑定与邀请码相关 schema migration：`xy_juzi_agent_binding` 物理列改为 `juzi_binding_id`，`xy_registration_invite` / `xy_tenant_source_binding` 已纳入正式库结构，旧空表与过渡列已清理 | 回读实体定义、Flyway migration 与线上 PostgreSQL DDL 执行结果；`cd apps/server && ./gradlew test` 待本次任务收口后复核 | 历史设计演进记录继续保留，仅用于追溯 |
| 2026-04-23 | 同步 persona category 契约文档：补充 `AiConfigCategory` / `SYS_PRESET`、列表可选 `category` 过滤、create/update/response 契约与前端启用前置条件 | 回读 `AiPersona` entity、`AiPersonaController`、`AiPersona*Request/Response` 与 `AiSettingsView` 当前实现；执行文档内容匹配检查 | 仍不提供 migration/backfill 脚本，上线前需人工加列并补齐历史数据 |
| 2026-04-23 | 跟进 persona category 发布策略变更：新增正式 schema migration，并将文档口径改为“migration 已有、backfill 仍无、上线前仍需人工补历史数据” | 回读 `db/migration` 命名风格与当前 persona category 文档；补充 `V20260423_01__add_persona_reply_style_category.sql` 后执行内容一致性检查 | 历史 persona 数据仍需人工补齐 `category`，否则 `AiSettingsView` 的 `category=SYS_PRESET` 过滤读不到记录 |

## 10. 版本记录

> 说明：旧版本记录中的“非空列/人工加列”表述仅用于追溯设计演进，当前发布口径以最新版本记录和正文描述为准。

| 版本 | 日期 | 修改人 | 修改内容 |
|---|---|---|---|
| v1.0 | 2026-04-02 | AI | 初版：从第一性原理重新设计，产出完整技术方案 |
| v1.1 | 2026-04-02 | AI | Agent 能力层改为通道无关的通用平台：Agent 上挂默认 persona_id；新增 AgentExecutionService 通用执行服务；Juzi binding 的 persona_id 改为可选覆盖；TASK-5 拆为 5a（通用服务）+ 5b（Juzi 适配）；新增模块边界图和未来通道接入示意 |
| v2.0 | 2026-04-03 | AI | 修正数据模型归属关系：modelCode 从 AiAgent 移至 JuziAgentBinding（通道绑定决定模型）；personaId 从 JuziAgentBinding 移除（Agent 决定 persona）；AgentExecutionService 改为接受外部传入 modelCode；基于当前代码现状重写任务列表（5 个 TASK），不做数据迁移/兼容层 |
| v2.1 | 2026-04-08 | AI | 修正 Juzi 账号绑定语义：查询键收敛为 `tenantId + botId`；`token` 仅为共享凭证，不再承担租户路由或账号身份；同步更新运行时链路、API 契约与任务边界 |
| v2.2 | 2026-04-09 | AI | 同步物理表重命名结果：`xy_juzi_token_binding` 已迁移为 `xy_juzi_wecom_account_binding`，更新本文表名与运行时链路描述 |
| v2.3 | 2026-04-09 | AI | 完成 schema 同步：`xy_juzi_agent_binding` 物理列名改为 `juzi_binding_id`，邀请码/来源绑定新表正式入库，旧空表与过渡列已清理 |
| v2.4 | 2026-04-23 | AI | 同步 persona category 契约：补充 `category` 非空列、`AiConfigCategory` 持久化说明、可选列表过滤与 `AiSettingsView` 启用前人工加列/补数前置条件 |
| v2.5 | 2026-04-23 | AI | 同步 persona category 发布策略：新增正式 schema migration，将 `category` 列口径修正为可空列，并保留“无 backfill、启用过滤前需人工补历史数据”前置条件 |
