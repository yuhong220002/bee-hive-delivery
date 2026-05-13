# AI模型供应商与模型切换需求文档

## 1. 背景与目标

### 1.1 背景

当前系统无 LLM 调用能力，业务侧在做 AI 对话、AI 分析、AI 自动化时，需要根据场景、成本、稳定性自由切换模型。缺少统一的 Provider/Model 管理与调用层。

### 1.2 目标

构建系统的多协议 LLM 调用中枢：

1. 实现真实 LLM 调用能力，支持多个 Provider 与协议族（如 OpenAI 兼容、Anthropic、Gemini），由后端统一适配。
2. 在数据库中统一管理 Provider/Model，并将认证信息（ProviderAuth）拆分到独立表、按租户隔离。
3. 提供统一调用入口，调用方按 `providerCode + modelCode` 选择模型，无需关心 Provider 协议与 SDK 细节。
4. 支持启动时配置加载与在线局部刷新，保障核心 AI 功能可用性。

## 2. 定位

本模块是后端基础能力模块，面向内部服务调用与管理端配置，不包含复杂 Agent 编排。

### 2.1 涉及内容

- LLM 调用层：支持多协议 Provider（OpenAI 兼容 / Anthropic / Gemini），通过统一适配层路由到对应 API 端点。
- Provider 配置管理（名称、类型、API 地址、协议族、状态）
- ProviderAuth 管理（按租户隔离，存储 API Key）
- Model 配置管理（模型标识、能力类型、上下文窗口、推理能力、工具调用、成本信息、状态）
- 统一调用入口（按 `providerCode + modelCode` 调用真实 LLM）

### 2.2 不涉及

- 前端管理页面（本需求阶段不实现）
- 多步 Agent 图编排（如复杂 LangGraph 工作流）
- Prompt 管理系统
- 训练/微调平台

## 3. 术语与定义

- **Provider**：模型供应商，如 OpenAI、Azure OpenAI、Anthropic、Gemini、本地兼容网关。
- **Provider Auth**：Provider 认证配置，独立于 Provider 主配置，存储密钥或令牌等认证参数。
- **Model**：具体模型实例，如 `gpt-4o-mini`、`claude-3-5-sonnet`。
- **能力类型**：按业务定义的能力分类，如 `chat`、`summary`、`extract`。
- **ProviderType / 协议族**：表示调用协议类型，如 `OPENAI_COMPATIBLE`、`ANTHROPIC_COMPATIBLE`、`GEMINI_COMPATIBLE` 等，用于决定构造哪种 API 客户端与请求格式。注意：智谱 GLM、Azure OpenAI、本地网关等均属 OpenAI 兼容协议，通过不同 `baseUrl` 区分。
- **API 端点（baseUrl）**：包含 host、端口与版本前缀的基础地址，例如 `https://api.z.ai/api/paas/v4`、`https://zenmux.ai/api/anthropic/v1`。

## 4. 用户与场景

### 4.1 角色

- 平台管理员：维护全局 Provider/Model 及 system 租户 ProviderAuth
- 租户管理员：当前阶段无独立操作；后续可维护租户级 ProviderAuth
- 业务服务开发者：通过统一服务调用 AI 能力

### 4.2 主场景

- 新增 Provider 与多个 Model（全局数据），并设置可用状态
- 为 system 租户配置 ProviderAuth
- 业务服务调用时按 `providerCode + modelCode` 命中目标模型，ProviderAuth 自动降级

### 4.3 边界场景

- 请求模型不存在：返回 `MODEL_NOT_FOUND` 错误
- 请求模型被禁用：返回 `MODEL_DISABLED` 错误
- 关联 Provider 被禁用：返回 `PROVIDER_DISABLED` 错误
- 无可用 ProviderAuth：返回 `PROVIDER_AUTH_MISSING` 错误

## 5. 核心规则

### 5.1 多租户与安全规则

- 租户 ID 仅允许从 Header `X-Tenant-Id` 获取。
- Provider 认证信息必须与 Provider 主配置分表存储，禁止混存。
- Provider/Model 为全平台统一数据，由 `system` 租户维护，所有租户共享只读。
- ProviderAuth 架构上按租户隔离（数据模型含 `tenant_id`），当前阶段仅 `system` 租户维护一份全局认证，所有租户共用；后续可扩展租户独立密钥。
- 租户只能读写自身租户下的 ProviderAuth 配置；当前阶段写入权限仅 `system` 租户开放。
- 每个 Provider 必须配置协议族（ProviderType）与 API 端点（baseUrl，需包含版本前缀），调用中枢据此选择对应协议客户端或 HTTP 适配器并路由到正确端点。

### 5.2 可用性规则

- 模型状态：`ENABLED` / `DISABLED`。
- Provider 状态：`ENABLED` / `DISABLED`。
- 仅当 Provider 与 Model 同时 `ENABLED` 时可被调用。

## 6. 功能清单

### 功能 1：Provider 管理

- 描述：新增/查询/更新/禁用 Provider。
- 规则：Provider 为全平台数据，`provider_code` 全局唯一（不含租户维度）。
- 异常：重复编码返回 `409 Conflict`。

### 功能 2：Provider 认证信息管理

- 描述：新增/查询/更新/禁用 Provider 认证信息。
- 规则：架构上按租户隔离，当前阶段仅 `system` 租户可维护；同一租户下同一 Provider 同一认证类型以 DB 唯一约束保证唯一（`tenant_id + provider_code + auth_type`），更新采用原地覆盖。
- 异常：Provider 不存在返回 `404 Not Found`；重复认证配置返回 `409 Conflict`。

### 功能 3：Model 管理

- 描述：新增/查询/更新/禁用 Model。
- 规则：Model 为全平台数据，`provider_code + model_code` 全局唯一（不含租户维度）。
- 字段：
  - `model_code`：模型唯一标识
  - `model_name`：模型显示名称
  - `capability`：能力类型（text/image 等）
  - `context_window`：上下文窗口大小
  - `output_limit`：输出长度限制
  - `reasoning`：是否支持推理
  - `tool_call`：是否支持工具调用
  - `cost_input`：输入成本（$/1M tokens）
  - `cost_output`：输出成本（$/1M tokens）
  - `temperature_default`：默认温度
  - `status`：启用状态
- 异常：重复模型返回 `409 Conflict`。

### 功能 4：统一调用入口

- 描述：业务方传入 `modelCode` 与 prompt，系统解析出目标 Provider + Model + ProviderAuth，并根据 ProviderType 选择对应协议客户端或 HTTP 适配器，向该 Provider 的 API 端点发起真实 LLM 请求并返回模型响应。
- 规则：调用侧不感知具体 Provider 协议与 SDK；ProviderAuth 优先按调用租户查找，未找到时回退到 `system` 租户。
- 异常：按具体原因返回对应错误码（`MODEL_NOT_FOUND` / `MODEL_DISABLED` / `PROVIDER_DISABLED` / `PROVIDER_AUTH_MISSING`）。

### 功能 5：服务启动加载

- 描述：服务启动时将 Provider/ProviderAuth/Model 配置加载到内存配置表，不做连通性或完整性校验。
- 规则：加载所有 `ENABLED` 状态的 Provider、Model（全局数据）与 ProviderAuth（所有租户，当前阶段实际仅 `system` 租户有数据）到内存；不校验关联完整性，缺失的关联在调用时按具体错误码返回。
- 异常：数据库连接等基础设施故障时阻止服务启动并返回明确错误。

### 功能 6：在线局部刷新（免重启）

- 描述：ProviderAuth/Provider/Model 配置变更后，支持在线局部刷新内存配置表。
- 规则：仅刷新受影响租户与受影响 provider/model 的缓存切片，不触发全量重建。
- 规则：ProviderAuth 变更后必须即时生效，禁止要求重启服务。
- 异常：局部刷新失败时返回明确错误并保留旧版本配置，保证服务可用。

## 7. 可观测性与运维要求

- 指标：`ai_call_total`、`ai_call_fail_total`、`ai_call_latency_ms`。
- 日志：必须包含 `tenantId`、`providerCode`、`modelCode`、`traceId`。
- 审计：记录配置变更（谁、租户、动作、前后值摘要）与调用决策事件；审计存储方案可在后续迭代细化。

## 8. 业务约束与风险

### 8.1 约束

- 仅支持文本类统一调用入口（chat/completion），暂不覆盖多模态输入。
- 业务模块禁止直接对接第三方 LLM SDK 或 HTTP API，所有 LLM 调用必须通过本模块的统一调用入口；调用中枢内部可以使用 LangChain4j 客户端或自研 HTTP 适配层封装多协议 Provider。

### 8.2 风险

- 第三方模型接口波动可能导致调用失败。
- 若目标 Model 未注册或对应 ProviderAuth 未配置，调用会返回具体错误码，需完善配置管理流程。

## 9. 验收标准

1. 新增 Provider、ProviderAuth 与 Model 后，查询接口可返回。
2. 服务启动时可成功加载可用配置到内存配置表。
3. 调用统一入口传入 `modelCode` 后，可调用真实 LLM 并返回模型响应内容。
4. 请求不存在模型返回 `MODEL_NOT_FOUND`、禁用模型返回 `MODEL_DISABLED`、Provider 禁用返回 `PROVIDER_DISABLED`、缺少认证返回 `PROVIDER_AUTH_MISSING`，均包含可读错误信息。
5. 不同租户 ProviderAuth 配置互不可见且互不影响。
6. 所有配置与调用日志包含 `tenantId` 与 `traceId`。
7. 更新 ProviderAuth 后无需重启服务即可生效。

## 10. 待确认（OPEN）

- 无

## 11. 外部扩展能力说明

- 外部同步能力已拆分到独立技术文档：`docs/技术设计/Models.dev模型元数据同步技术方案.md`。
- 本文仅定义核心 Provider/ProviderAuth/Model 管理与调用需求，不展开外部同步实现细节。

## 12. 版本记录

| 版本 | 日期 | 修改人 | 修改内容 |
|------|------|--------|----------|
| v2.0 | 2026-02-18 | Sisyphus | 目标与范围改为多协议 LLM 调用中枢；引入 ProviderType/协议族与 API 端点（baseUrl）概念；统一调用入口改为按 ProviderType 选择协议客户端 |
| v1.9 | 2026-02-18 | Sisyphus | 重新定位目标：强调真实 LLM 调用能力（基于 LangChain4j）；移除加密存储要求 |
| v1.8 | 2026-02-17 | Sisyphus | Model 增加能力字段（reasoning、tool_call、cost、output_limit）支持外部同步与业务筛选 |
| v1.7 | 2026-02-17 | Sisyphus | Provider/Model 改为全局唯一（去掉 tenant_id 维度）；启动加载去掉完整性校验，只加载不验证；ProviderAuth 调用降级逻辑明确 |
| v1.6 | 2026-02-17 | Sisyphus | 外部同步能力拆分为独立文档，主需求文档仅保留引用 |
| v1.5 | 2026-02-17 | Sisyphus | 新增外部独立同步功能（Models.dev） |
| v1.4 | 2026-02-17 | Sisyphus | 移除 Route，改为按 providerCode + modelCode 直接选择模型 |
| v1.3 | 2026-02-17 | Sisyphus | 增补在线局部刷新（免重启）要求 |
| v1.2 | 2026-02-17 | Sisyphus | 增补 ProviderAuth 仅存放于 system 租户规则 |
| v1.1 | 2026-02-17 | Sisyphus | 按确认方案补充 ProviderAuth 分表与启动加载要求 |
| v1.0 | 2026-02-17 | Sisyphus | 初版 |
