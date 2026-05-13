# LLM 调用中枢技术方案

## 1. 目标与需求对齐

- 对应需求文档：`docs/需求设计/AI模型供应商与模型切换需求文档.md`
- 目标摘要：实现系统的多协议 LLM 调用中枢，基于 LangChain4j 官方模块提供多协议调用能力（OpenAI、Anthropic、Gemini），不自造 HTTP 适配器；落地 Provider/Model（全局唯一）与 ProviderAuth（租户隔离）配置中心；支持从 Models.dev 批量同步模型元数据；支持 ProviderAuth 租户降级（当前租户 → system）与在线刷新。
- 非目标摘要：不实现前端管理界面、不实现复杂 Agent 图编排、不实现 Prompt 平台。

## 2. 现状与复用点

- 现有可复用能力：
  - `BaseModel`（统一 id/tenantId/时间字段）
  - `TenantContextAccessor` 与租户过滤机制
  - 统一响应 `ApiResponse` 与 Controller 规范
  - 认证与审计过滤链
- 新增原因：当前系统无 LLM 调用能力，缺少 Provider/Model 的结构化配置与统一执行层。

## 3. 方案总览

- 一句话方案：在 `apps/server` 新增 `aimodel` 领域模块，实现多协议调用适配层：对 OpenAI 兼容协议使用 `langchain4j-open-ai`，对 Anthropic 使用 `langchain4j-anthropic`，对 Gemini 使用 `langchain4j-google-ai-gemini`；数据库存储 Provider/ProviderAuth/Model；服务启动时加载可用配置到内存配置表；运行时按 `providerCode + modelCode` 解析 ProviderType 并调用目标模型；支持从 Models.dev 批量同步模型元数据。
- 技术选型：
  - **LangChain4j (0.36.0)**：
    - `langchain4j-open-ai`：OpenAI、Azure OpenAI、智谱 GLM、DeepSeek 等 OpenAI 兼容协议。
    - `langchain4j-anthropic`：Anthropic Claude 系列专用模块。
    - `langchain4j-google-ai-gemini`：Google AI Gemini 系列专用模块。
  - **JPA + PostgreSQL**：持久化 Provider/ProviderAuth/Model 配置。
  - **Micronaut Service**：封装模型解析、协议分发、客户端构建、调用执行。
- 关键取舍：
  - 本期仅支持文本对话类调用接口，优先保证可用性与可切换性。
  - 认证信息独立分表存储，支持租户隔离与降级。
  - 不引入 Route；由调用方显式传入 `modelCode`，避免后续迁移遗漏。

## 4. 详细设计

### 4.1 模块边界

```
com.xiaoyi.aimodel
├── controller        # Provider/ProviderAuth/Model 管理API + 统一调用API + 外部同步API
├── service           # 配置管理、启动加载、模型解析、模型调用、外部同步
├── repository        # 数据访问
├── entity            # Provider/ProviderAuth/Model 实体
├── dto               # 请求与响应对象
├── enums             # ProviderType/ConfigStatus/SyncStatus 等枚举
└── exception         # 领域异常（AiInvokeException/AiExternalSyncException）
```

### 4.2 数据模型

#### 表 1：`xy_ai_provider`

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `provider_code` | VARCHAR | 全局唯一供应商编码 |
| `provider_type` | ENUM | 协议族（OPENAI_COMPATIBLE/ANTHROPIC_COMPATIBLE/GEMINI_COMPATIBLE） |
| `base_url` | VARCHAR | API 端点基础地址，需包含版本前缀 |
| `doc_url` | VARCHAR | 官方文档链接 |
| `timeout_seconds` | INTEGER | Provider 级超时配置，默认 10s |
| `status` | ENUM | ENABLED/DISABLED |
| `description` | VARCHAR | 供应商描述 |

- 唯一约束：`provider_code`（全局唯一，不含租户维度）
- 数据归属：全平台统一数据，由 `system` 租户维护，所有租户共享只读。
- 协议族说明：智谱 GLM、Azure OpenAI、本地网关等均属 OpenAI 兼容协议，通过不同 `base_url` 区分。

#### 表 2：`xy_ai_provider_auth`

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `provider_code` | VARCHAR | 关联供应商编码 |
| `auth_type` | ENUM | 认证类型 |
| `auth_payload` | JSON | 认证信息（含密钥等敏感数据） |
| `status` | ENUM | ENABLED/DISABLED |
| `description` | VARCHAR | 描述 |

- 唯一约束：`tenant_id + provider_code + auth_type`
- 租户规则：架构上按租户隔离（数据模型含 `tenant_id`），当前阶段仅 `system` 租户维护一份全局认证；调用时优先按调用租户查找，未找到则降级使用 `system` 租户配置。

#### 表 3：`xy_ai_model`

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `model_code` | VARCHAR | 全局唯一模型编码 |
| `provider_code` | VARCHAR | 关联供应商编码（外键） |
| `model_name` | VARCHAR | 模型显示名称 |
| `capability` | VARCHAR | 能力类型（text/image 等） |
| `context_window` | INTEGER | 上下文窗口大小 |
| `output_limit` | INTEGER | 输出长度限制（tokens） |
| `reasoning` | BOOLEAN | 是否支持推理能力 |
| `tool_call` | BOOLEAN | 是否支持工具调用 |
| `cost_input` | DECIMAL | 输入成本（$/1M tokens） |
| `cost_output` | DECIMAL | 输出成本（$/1M tokens） |
| `temperature_default` | DECIMAL | 默认温度参数 |
| `status` | ENUM | ENABLED/DISABLED |

- 唯一约束：`provider_code + model_code`（全局唯一，不含租户维度）
- 数据归属：全平台统一数据，由 `system` 租户维护，所有租户共享只读。

### 4.3 多协议调用适配层

#### 协议类型枚举（AiProviderType）

| 协议族 | 实现方式 | 适用场景 |
| --- | --- | --- |
| `OPENAI_COMPATIBLE` | LangChain4j `langchain4j-open-ai` | OpenAI、Azure OpenAI、智谱 GLM、DeepSeek 等 OpenAI 兼容 API |
| `ANTHROPIC_COMPATIBLE` | LangChain4j `langchain4j-anthropic` | Anthropic Claude 系列 |
| `GEMINI_COMPATIBLE` | LangChain4j `langchain4j-google-ai-gemini` | Google Gemini 系列 |

#### 调用器架构

```
AiInvokeService
    ↓
AiInvocationAdapter
    ↓
AiProviderInvokerRegistry
    ├── OpenAiCompatibleInvoker (langchain4j-open-ai)
    ├── AnthropicCompatibleInvoker (langchain4j-anthropic)
    └── GeminiCompatibleInvoker (langchain4j-google-ai-gemini)
```

- **AiProviderInvoker**：调用器接口，定义协议客户端契约。
- **AiProviderInvokerRegistry**：调用器注册表，按 ProviderType 路由到对应实现。
- **OpenAiCompatibleInvoker**：使用 LangChain4j `OpenAiChatModel` 构建客户端，支持自定义 `base_url` 覆盖默认端点。
- **AnthropicCompatibleInvoker**：使用 LangChain4j `AnthropicChatModel` 构建客户端，支持自定义 `baseUrl`。
- **GeminiCompatibleInvoker**：使用 LangChain4j `GoogleAiGeminiChatModel` 构建客户端。

### 4.4 启动加载与运行时调用流程

#### 启动加载流程

1. 服务启动监听 `ServerStartupEvent`。
2. 分别加载所有 `ENABLED` 状态的 Provider、Model（全局数据）与 ProviderAuth（当前仅 `system` 租户）。
3. 构建内存配置表（`AiConfigSnapshot`）并原子替换 `AiConfigRegistry` 引用。
4. 不做关联完整性校验或连通性验证，缺失的关联在调用时按具体错误码返回。

#### 在线局部刷新流程（免重启）

1. ProviderAuth/Provider/Model 管理 API 成功写库后，发布 `AiConfigChangedEvent`。
2. `AiConfigRefreshListener` 按变更维度计算受影响缓存键。
3. 对 ProviderAuth 变更仅重建受影响配置切片；对 Provider/Model 变更执行全量重建。
4. 通过原子替换更新内存配置引用，刷新失败时保持旧配置版本继续服务。

#### 运行时调用流程

1. 接收调用请求（`providerCode + modelCode + prompt + temperature + options`）。
2. `AiModelResolverService` 从内存配置表按 `providerCode + modelCode` 解析目标 Model，未找到返回 `MODEL_NOT_FOUND`。
3. 校验 Model 状态为 `ENABLED`，否则返回 `MODEL_DISABLED`。
4. 查找关联 Provider 并校验状态为 `ENABLED`，否则返回 `PROVIDER_DISABLED`。
5. 按调用租户 `tenantId` 查找 ProviderAuth；未找到则降级查找 `system` 租户；仍未找到返回 `PROVIDER_AUTH_MISSING`。
6. `AiInvocationAdapter` 根据 Provider 的 `provider_type` 通过 `AiProviderInvokerRegistry` 选择对应调用器。
7. 调用器使用 ProviderAuth 的认证参数和 Provider 的 `base_url` 组装请求并执行 LLM 调用。

### 4.5 外部元数据同步

#### 数据源

- 源地址：`https://models.dev/api.json`
- 请求方式：HTTP GET，支持 `ETag` + `If-None-Match` 条件请求。

#### 同步流程

1. 管理员调用 `POST /api/v1/ai/external-sync/execute` 手动触发同步。
2. `ExternalSyncService` 使用 CAS 锁控制并发（`external_sync_execution_lock` 配置项）。
3. `ModelsDevSyncClient` 拉取外部数据，支持 ETag 条件请求（30 秒超时）。
4. `ExternalSyncMutationService` 执行 Provider/Model 增改，调用 `AuditService` 记录审计日志。
5. 更新 `xy_platform_config` 中的 `etag`、`last_executed_at`、`last_status`。
6. 发布 `AiConfigChangedEvent` 触发内存配置刷新。

#### 字段映射

| Models.dev 字段 | 本地字段 | 说明 |
| --- | --- | --- |
| Provider.id | provider_code | 供应商唯一标识 |
| Provider.name | description | 供应商名称 |
| Provider.api | base_url | API 基础地址 |
| Provider.doc | doc_url | 官方文档链接 |
| Model.id | model_code | 模型唯一标识 |
| Model.name | model_name | 模型名称 |
| Model.modalities.output | capability | 能力类型 |
| Model.limit.context | context_window | 上下文窗口 |
| Model.limit.output | output_limit | 输出长度限制 |
| Model.reasoning | reasoning | 是否支持推理 |
| Model.tool_call | tool_call | 是否支持工具调用 |
| Model.cost.input | cost_input | 输入成本 |
| Model.cost.output | cost_output | 输出成本 |

- **新增规则**：外部存在、本地不存在 → 新增记录，`status` 默认 `DISABLED`。
- **更新规则**：外部存在、本地存在 → 仅更新元数据字段，**不覆盖** `status`、`temperature_default` 等运维配置。
- **删除规则**：外部不存在、本地存在 → **不删除**，仅记录审计日志。

### 4.6 API 契约

#### 配置管理 API

| API | 方法 | 路径 | 说明 |
| --- | --- | --- | --- |
| 创建Provider | POST | /api/v1/ai/providers | 新增 Provider（全局唯一） |
| 查询Provider列表 | GET | /api/v1/ai/providers | 查询所有 Provider |
| 更新Provider | PUT | /api/v1/ai/providers/{providerCode} | 更新 Provider 配置 |
| 切换Provider状态 | PATCH | /api/v1/ai/providers/{providerCode}/status | 禁用/启用 |
| 创建ProviderAuth | POST | /api/v1/ai/provider-auths | 新增认证信息（当前仅 system 租户） |
| 查询ProviderAuth列表 | GET | /api/v1/ai/provider-auths | 查询当前租户的认证信息 |
| 更新ProviderAuth | PUT | /api/v1/ai/provider-auths/{id} | 原地覆盖认证信息 |
| 切换ProviderAuth状态 | PATCH | /api/v1/ai/provider-auths/{id}/status | 禁用/启用 |
| 创建Model | POST | /api/v1/ai/models | 新增 Model（全局唯一） |
| 查询Model列表 | GET | /api/v1/ai/models | 查询所有 Model |
| 更新Model | PUT | /api/v1/ai/models/{providerCode}/{modelCode} | 更新 Model 配置 |
| 切换Model状态 | PATCH | /api/v1/ai/models/{providerCode}/{modelCode}/status | 禁用/启用 |

#### 统一调用 API

| API | 方法 | 路径 | 说明 |
| --- | --- | --- | --- |
| AI调用 | POST | /api/v1/ai/invoke | 按 providerCode + modelCode 调用 LLM |

#### 外部同步 API

| API | 方法 | 路径 | 说明 |
| --- | --- | --- | --- |
| 执行同步 | POST | /api/v1/ai/external-sync/execute | 手动触发 Models.dev 同步 |
| 查询状态 | GET | /api/v1/ai/external-sync/status | 查询上次同步时间与结果 |

### 4.7 错误码映射

| 错误码 | HTTP 状态 | 触发条件 | 说明 |
| --- | --- | --- | --- |
| `MODEL_NOT_FOUND` | 404 | providerCode/modelCode 在内存配置表中不存在 | 模型未注册或未加载 |
| `MODEL_DISABLED` | 403 | Model 状态为 `DISABLED` | 模型已禁用 |
| `PROVIDER_DISABLED` | 403 | 关联 Provider 状态为 `DISABLED` | 供应商已禁用 |
| `PROVIDER_AUTH_MISSING` | 404 | 当前租户与 system 租户均无可用 ProviderAuth | 缺少认证配置 |
| `PROVIDER_TYPE_UNSUPPORTED` | 500 | ProviderType 无对应调用器注册 | 协议路由配置错误 |
| `PROVIDER_CONFIG_INVALID` | 500 | Provider 配置缺失或无效 | 调用配置错误 |
| `PROVIDER_TIMEOUT` | 504 | 上游调用超时 | 调用超时 |
| `PROVIDER_UPSTREAM_ERROR` | 502 | 上游返回非 2xx 或网络错误 | 上游服务异常 |
| `PROVIDER_RESPONSE_INVALID` | 502 | 上游响应结构无法解析 | 协议返回不符合预期 |
| `INTERNAL_ERROR` | 500 | 非预期内部异常 | 服务内部错误 |

### 4.8 安全/权限/审计

- 租户来源：仅 `X-Tenant-Id` Header。
- 鉴权：管理 API 要求登录态；调用 API 按业务端鉴权规则执行。
- 租户隔离：Provider/Model 为全局数据；ProviderAuth 按 `tenant_id` 隔离。
- ProviderAuth 返回：认证信息以脱敏形式返回（`authPayloadMasked`）。
- 外部同步权限：仅 `system` 租户管理员可执行同步操作。
- 审计：记录配置变更与调用决策，变更记录写入 `xy_audit_log`。

### 4.9 可靠性与可观测性

- 超时控制：Provider 级超时配置，默认 10s。
- 启动加载：加载所有 `ENABLED` 状态配置到内存，不做连通性验证。
- 配置刷新：管理接口更新后触发局部刷新，免重启生效。
- 指标：`ai_call_total`、`ai_call_fail_total`、`ai_call_latency_ms`。
- 日志：结构化日志包含 `tenantId`、`providerCode`、`modelCode`、`traceId`。
- 同步日志：记录 `syncId`、`status`、`etag`、`duration`、变更数量。

## 5. 上线策略

- 灰度策略：先仅启用 `system` 租户基础配置，再按租户逐步开通。
- 回滚策略：关闭新模块调用开关，回退到固定模型配置（保留表结构不删）。

## 6. 任务拆解（仅追加）

> 说明：每个任务前必须添加状态标记 `[ ]`，状态值为 `[ ]` 待办、`[→]` 进行中、`[✓]` 已完成。

### 6.1 核心调用能力（原 AI模型供应商与模型切换）

- [✓] 任务 1：新增 `aimodel` 领域实体与 Repository（Provider/Model 全局表 + ProviderAuth 租户隔离表），依赖：无。
- [✓] 任务 2：实现配置管理 Service（Provider/ProviderAuth/Model CRUD + 状态校验 + 唯一约束），依赖：任务 1。
- [✓] 任务 3：实现启动加载组件（`ServerStartupEvent` 加载所有 ENABLED 配置到内存 + 原子替换），依赖：任务 2。
- [✓] 任务 4：实现在线局部刷新组件（配置变更事件 + 切片重建 + 原子替换），依赖：任务 3。
- [✓] 任务 5：实现模型解析 Service（按 `providerCode + modelCode` 解析全局 Model，按 `tenantId` 查找 ProviderAuth 并降级到 `system`），依赖：任务 4。
- [✓] 任务 6：实现多协议调用适配层（按 ProviderType 分支构建对应协议客户端或 HTTP 适配器），依赖：任务 5。
- [✓] 任务 7：实现统一调用 Service（模型调用 + 错误码映射），依赖：任务 6。
- [✓] 任务 8：实现 Controller 与 DTO（管理 API + 调用 API），依赖：任务 2、7。
- [✓] 任务 9：审计记录接入，依赖：任务 2、8。
- [✓] 任务 10：补齐单元测试/集成测试并执行 `./gradlew test`，依赖：任务 8、9。
- [✓] 任务 11：扩展 AiModel/AiProvider 实体字段（AiModel +5 字段，AiProvider +1 字段），依赖：任务 10。
- [✓] 任务 12：扩展 `AiProviderType` 枚举（OPENAI/ANTHROPIC/GEMINI 三种协议族），依赖：任务 11。
- [✓] 任务 13：改造 `AiInvocationAdapter` 为多协议路由（LangChain4j + HTTP 适配器），依赖：任务 12。
- [✓] 任务 14：接入 Provider 级超时配置（timeout_seconds 字段全链路贯通），依赖：任务 13。
- [✓] 任务 15：补齐多 ProviderType 路由测试用例，依赖：任务 14。
- [✓] 任务 16：追加执行记录与文档闭环，依赖：任务 15。

### 6.3 LangChain4j 模块化重构

- [✓] 任务 L1：添加 `langchain4j-anthropic` 和 `langchain4j-google-ai-gemini` 依赖，依赖：无。
- [✓] 任务 L2：重构 `AnthropicCompatibleInvoker` 使用 LangChain4j `AnthropicChatModel`，依赖：任务 L1。
- [✓] 任务 L3：重构 `GeminiCompatibleInvoker` 使用 LangChain4j `GoogleAiGeminiChatModel`，依赖：任务 L1。
- [✓] 任务 L4：删除不再需要的 `AbstractHttpProviderInvoker` 和 `AiProtocolHttpClient`，依赖：任务 L2、L3。
- [✓] 任务 L5：更新测试用例适配 LangChain4j 模块化实现，依赖：任务 L4。
- [✓] 任务 L6：更新技术文档反映 LangChain4j 模块化集成，依赖：任务 L5。

### 6.2 外部元数据同步能力（原 Models.dev 同步）

- [✓] 任务 S1：创建 ExternalSyncService 骨架与 HTTP 客户端（ETag + If-None-Match 条件请求），依赖：无。
- [✓] 任务 S2：实现配置项存储读写（xy_platform_config 读取/更新 etag、last_executed_at、last_status），依赖：任务 S1。
- [✓] 任务 S3：实现 JSON 解析与字段映射（Models.dev API → Provider/Model 实体），依赖：任务 S2。
- [✓] 任务 S4：实现差异对比与变更执行（对比本地、执行增改、调用 AuditService 记录审计），依赖：任务 S3。
- [✓] 任务 S5：实现并发控制（CAS 乐观锁 + 409 Conflict 返回），依赖：任务 S4。
- [✓] 任务 S6：实现 Controller 与 DTO（execute + status 两个端点），依赖：任务 S5。
- [✓] 任务 S7：实现权限控制（仅 system 租户管理员可调用），依赖：任务 S6。
- [✓] 任务 S8：补齐测试（304/200/异常/并发/权限场景），依赖：任务 S7。

## 7. 测试策略与用例

### 7.1 配置管理测试

- Provider/Model 全局唯一创建、重复 409、禁用。
- ProviderAuth 租户隔离创建、重复 409、跨租户不可见。

### 7.2 启动与刷新测试

- 服务启动时加载所有 ENABLED 配置到内存配置表。
- 更新 ProviderAuth 后触发局部刷新并立即生效，服务无需重启。

### 7.3 调用测试

- 指定 modelCode 成功调用。
- 不存在返回 `MODEL_NOT_FOUND`。
- 禁用返回 `MODEL_DISABLED`。
- Provider 禁用返回 `PROVIDER_DISABLED`。
- 无 auth 返回 `PROVIDER_AUTH_MISSING`。
- ProviderAuth 降级到 system 租户成功。
- 多 ProviderType（OPENAI/ANTHROPIC/GEMINI）按预期路由到不同端点。

### 7.4 外部同步测试

- `304` 命中：不修改 Provider/Model 记录，更新 `last_status=NO_UPDATE`。
- `200` 更新：Provider/Model 正确增/改，`status` 字段不被覆盖。
- 异常场景：网络失败、JSON 异常时事务回滚。
- 并发测试：同时触发两次同步，后者返回 `409`。
- 权限测试：非 system 租户调用返回 `403`。

### 7.5 验证命令

```bash
cd apps/server && ./gradlew test
```

## 8. 风险与未决项

- [RISK-1] 第三方 Provider 响应协议差异会带来适配复杂度，需在适配层统一归一。
- [RISK-2] 调用方若未正确传递 `modelCode` 会导致调用失败。
- [OPEN] 无。

## 8.1 协议覆盖分析与扩展指南

### 当前支持的协议（3 种）

| 协议类型 | LangChain4j 模块 | 覆盖 Provider |
| --- | --- | --- |
| `OPENAI_COMPATIBLE` | `langchain4j-open-ai` | OpenAI、Azure OpenAI、智谱 GLM、DeepSeek、Groq、xAI、Ollama 等 |
| `ANTHROPIC_COMPATIBLE` | `langchain4j-anthropic` | Anthropic Claude 系列 |
| `GEMINI_COMPATIBLE` | `langchain4j-google-ai-gemini` | Google AI Gemini 系列 |

### 协议推断逻辑

`ExternalSyncMutationService.inferProviderType()` 根据 Models.dev 的 `env` 字段推断协议类型：

| 条件 | 推断结果 | 日志 |
| --- | --- | --- |
| env 包含 `ANTHROPIC` | `ANTHROPIC_COMPATIBLE` | 无 |
| env 包含 `GEMINI` 或 `GOOGLE` | `GEMINI_COMPATIBLE` | 无 |
| env 包含 `OPENAI` 或 `API_KEY` | `OPENAI_COMPATIBLE` | 无 |
| 默认回退 | `OPENAI_COMPATIBLE` | **WARN 日志提示** |

### 回退告警机制

当协议类型无法精确推断时，系统会：
1. 回退到 `OPENAI_COMPATIBLE`（大多数 Provider 支持该协议）
2. 输出 WARN 日志：`Provider [xxx] 协议类型无法精确推断，回退到 OPENAI_COMPATIBLE。如需支持专用 API，请扩展 AiProviderType`

运维可通过监控 WARN 日志发现需要扩展的协议。

### 扩展新协议步骤

1. **添加枚举值**：在 `AiProviderType` 枚举中新增协议类型（如 `MISTRAL_COMPATIBLE`）。
2. **添加依赖**：在 `build.gradle` 中添加 LangChain4j 对应模块（如 `langchain4j-mistral-ai`）。
3. **实现调用器**：创建新的 `XxxCompatibleInvoker` 实现 `AiProviderInvoker` 接口。
4. **更新推断逻辑**：在 `inferProviderType()` 中添加对应的 env 关键词匹配。
5. **补充测试**：新增调用器单元测试和集成测试。

### 可选扩展的协议（按 LangChain4j 支持情况）

| 协议 | LangChain4j 模块 | 适用场景 |
| --- | --- | --- |
| Mistral AI | `langchain4j-mistral-ai` | Mistral 官方 API |
| Azure OpenAI | `langchain4j-azure-open-ai` | Azure 托管 OpenAI |
| Amazon Bedrock | `langchain4j-bedrock` | AWS Bedrock 托管模型 |
| Google Vertex AI | `langchain4j-vertex-ai-gemini` | GCP Vertex AI 托管模型 |

## 9. 执行记录（文末，且仅追加）

> 说明：执行记录仅用于追溯，不代表当前规则。任务状态以第 6 节标记为准。

### 9.1 核心调用能力执行记录

| 日期 | 任务/变更 | 测试/验证 | 遗留/风险 |
| --- | --- | --- | --- |
| 2026-02-17 | 技术方案初版 | 文档检查通过 | 无 |
| 2026-02-17 | [TASK-1-START] 实体与Repository实现开始 | 进入开发阶段 | 无 |
| 2026-02-17 | [TASK-1-DONE] 完成实体、唯一约束与Repository接口落地 | 编译通过 | 无 |
| 2026-02-17 | [TASK-2-DONE] 完成 Provider/ProviderAuth/Model 管理 Service | 单测覆盖关键路径 | 无 |
| 2026-02-17 | [TASK-3-DONE] 完成启动加载（仅加载，不做连通性校验） | 集成测试通过 | 无 |
| 2026-02-17 | [TASK-4-DONE] 完成刷新监听与失败保留旧快照策略 | 集成测试通过 | 无 |
| 2026-02-17 | [TASK-5-DONE] 完成 modelCode 解析与 tenant->system ProviderAuth 降级 | 新增单测通过 | 无 |
| 2026-02-17 | [TASK-6-DONE] 完成调用适配层骨架 | 编译通过 | 待实现真实 LLM 调用 |
| 2026-02-17 | [TASK-7-DONE] 完成错误码映射 | 单测覆盖通过 | 无 |
| 2026-02-17 | [TASK-8-DONE] 完成 API 契约落地 | 编译通过 | 无 |
| 2026-02-17 | [TASK-9-DONE] 完成审计记录接入 | 测试通过 | 无 |
| 2026-02-17 | [TASK-10-DONE] 执行 `./gradlew test` 通过 | 全量测试通过 | 无 |
| 2026-02-17 | [TASK-11-DONE] 完成实体字段扩展 | `./gradlew test` 通过 | 无 |
| 2026-02-18 | [TASK-12-DONE] 完成 AiProviderType 扩展（OPENAI/ANTHROPIC/GEMINI） | 编译通过 | 无 |
| 2026-02-18 | [TASK-13-DONE] 完成 LangChain4j/HTTP 适配器多协议路由 | `./gradlew test` 通过 | 无 |
| 2026-02-18 | [TASK-14-DONE] 完成 timeout_seconds 字段与默认值 10s | `./gradlew test` 通过 | 无 |
| 2026-02-18 | [TASK-15-DONE] 新增多协议族路由测试场景 | `./gradlew test` 通过 | 无 |
| 2026-02-18 | [TASK-16-DONE] 执行记录与需求-技术-代码对齐复核完成 | 文档复核完成 | 无 |
| 2026-02-18 | [ALIGNMENT-REVIEW-DONE] 明确 ZHIPU/GLM 按 OpenAI 兼容处理，协议族保持三类 | `./gradlew test` 通过 | 无 |
| 2026-02-18 | [BEST-PRACTICE-DONE] 调用器注册表路由对齐、错误码文档补全、HTTP 重试退避补强 | `./gradlew test` 通过 | 无 |

### 9.2 外部同步能力执行记录

| 日期 | 任务/变更 | 测试/验证 | 遗留/风险 |
| --- | --- | --- | --- |
| 2026-02-17 | [TASK-S1-START] ExternalSyncService 骨架与 HTTP 客户端实现开始 | 进入开发阶段 | 无 |
| 2026-02-17 | [TASK-S1-RESTART] 按 Micronaut 4.x API 重新实现 | 进入开发阶段 | 无 |
| 2026-02-17 | [TASK-S1~S8-DONE] 完成 external-sync 全部功能与测试 | `./gradlew test` 通过 | 删除规则为"仅计数+审计" |
| 2026-02-17 | [DOC-ALIGN-DONE] 并发控制章节与代码实现对齐 | 文档检查通过 | 无 |

### 9.3 文档融合记录

| 日期 | 任务/变更 | 测试/验证 | 遗留/风险 |
| --- | --- | --- | --- |
| 2026-03-29 | [DOC-MERGE-START] 将 AI模型供应商与模型切换技术方案 与 Models.dev模型元数据同步技术方案 融合为统一的 LLM调用中枢技术方案 | 文档融合完成 | 需删除原文档 |

### 9.4 LangChain4j 模块化重构记录

| 日期 | 任务/变更 | 测试/验证 | 遗留/风险 |
| --- | --- | --- | --- |
| 2026-03-29 | [TASK-L1-DONE] 添加 langchain4j-anthropic、langchain4j-google-ai-gemini 依赖 | 依赖下载成功 | 无 |
| 2026-03-29 | [TASK-L2-DONE] 重构 AnthropicCompatibleInvoker 使用 LangChain4j AnthropicChatModel | 编译通过 | 无 |
| 2026-03-29 | [TASK-L3-DONE] 重构 GeminiCompatibleInvoker 使用 LangChain4j GoogleAiGeminiChatModel | 编译通过 | 无 |
| 2026-03-29 | [TASK-L4-DONE] 删除 AbstractHttpProviderInvoker、AiProtocolHttpClient、AiProtocolHttpClientTest | 代码清理完成 | 无 |
| 2026-03-29 | [TASK-L5-DONE] 更新 AiInvocationAdapterTest 适配 LangChain4j 模块化实现 | `./gradlew test` 通过 | 无 |
| 2026-03-29 | [TASK-L6-DONE] 更新技术文档反映 LangChain4j 模块化集成 | 文档更新完成 | 无 |
| 2026-03-29 | [代码补强] 添加协议回退 WARN 日志，便于运维发现需要扩展的协议 | 代码更新完成 | 无 |
| 2026-03-29 | [文档补充] 添加协议覆盖分析与扩展指南章节 | 文档更新完成 | 无 |

## 10. 版本记录

| 版本 | 日期 | 修改人 | 修改内容 |
| --- | --- | --- | --- |
| v3.2 | 2026-03-29 | Agent | 添加协议回退 WARN 日志和扩展指南文档 |
| v3.1 | 2026-03-29 | Agent | LangChain4j 模块化重构：Anthropic/Gemini 调用器改用官方模块，删除自造 HTTP 适配器 |
| v3.0 | 2026-03-29 | Agent | 融合两份技术文档为统一的《LLM 调用中枢技术方案》 |
| v2.x | 2026-02-17~23 | Sisyphus/Codex | 原 AI模型供应商与模型切换技术方案 历史版本（v1.0~v2.5） |
| v2.x | 2026-02-17~23 | Sisyphus/Codex | 原 Models.dev模型元数据同步技术方案 历史版本（v1.0~v2.6） |
