# 消息管理侧边栏 LLM 低 Token 技术方案

## 1. 需求背景
在消息管理页面右侧侧边栏展示用户情绪、意图、阶段及推荐话术，旨在提升客服效率。为了在保证效果的同时降低 Token 消耗，方案采用“低频分析、按需生成、强缓存、弱实时”的策略。

## 2. 核心设计原则
- **快照为王**：`InboxSidebarSnapshot` 是侧边栏所有 LLM 信息的唯一真相源。
- **按需生成**：推荐话术仅在“人工接管”状态下生成。
- **双 Revision Key**：通过 `insightRevisionKey` 和 `suggestionRevisionKey` 精确控制缓存失效。
- **异步非阻塞**：页面读取优先返回现有快照，不阻塞等待 LLM 计算。
- **廉价分析链**：情绪/意图/阶段走结构化 JSON 分析，禁用工具调用。

## 3. 技术实现

### 3.1 数据模型
- **实体**：`InboxSidebarSnapshot` (xy_inbox_sidebar_snapshot)
- **关键字段**：
  - `insightStatus`: `pending|ready|failed|stale|skipped`
  - `suggestionStatus`: `hidden|pending|ready|failed|stale`
  - `insightJson`: 存储情绪、意图、阶段、摘要等结构化数据。
  - `suggestedRepliesJson`: 存储推荐话术。
  - `claimState`: `CLAIMED|UNCLAIMED`，决定是否生成建议。

### 3.2 缓存失效矩阵 (Revision Key)
- **Insight Revision Key**: `sha256(tenantId|conversationKey|latestEligibleInboundMessageId|latestEligibleInboundTextHash|analysisPromptVersion|profileVersion)`
- **Suggestion Revision Key**: `sha256(insightRevisionKey|claimState|assignedAgentId|juziAgentId|providerCode|modelCode|personaVersion|replyStyleVersion|suggestionPromptVersion|latestOutboundMessageId)`

### 3.3 事件驱动刷新
系统通过 `InboxSidebarRefreshCoordinator` 监听以下事件并触发刷新：
1. **有效客户消息入站**：`insight` 标记为 `stale`，触发异步刷新；若已接管，链式触发 `suggestions` 刷新。
2. **消息发送成功**：仅 `suggestions` 标记为 `stale`，触发异步刷新。
3. **接管状态变更**：`suggestions` 立即失效。从 `unclaimed` -> `claimed` 触发刷新；从 `claimed` -> `unclaimed` 立即隐藏建议。
4. **客户画像变更**：`insight` 标记为 `stale`，触发异步刷新。

### 3.4 异步执行行为
- **冷读 (Cold Read)**：若无快照，立即创建 `pending` 快照并返回，不阻塞请求线程。
- **执行器**：`AiBackedInboxSidebarRefreshExecutor` 使用 Micronaut `TaskExecutors.BLOCKING` 异步执行 LLM 调用。
- **Single-flight**：同一 `tenantId + conversationKey + section + revisionKey` 的并发刷新请求只会入队一次。

### 3.5 观测与审计
- **指标**：记录命中缓存、跳过生成、失败次数及 Token 消耗（或字符数替代指标）。
- **审计日志**：手动刷新操作记录 `operatorId`、`conversationKey`、`section` 及 `basedOnRevisionKey`。
- **脱敏**：日志中禁止记录客户原文、手机号、微信号等敏感信息。

## 4. 接口契约
- **WebSocket Command**: `fetch_sidebar_snapshot`, `refresh_sidebar_insight`, `refresh_sidebar_suggestions`
- **WebSocket Event**: `sidebar_invalidated`, `sidebar_ready`, `sidebar_failed` (仅携带元数据，不含富负载)

## 5. 待决与已决项
### 5.1 待决项 (OPEN)
- [ ] 订单信息卡片目前维持占位，未接入真实数据。
- [ ] 暂不支持流式 Token 输出，以降低前端渲染复杂度和 Token 成本。
- [ ] 结构化分析失败时不做自然语言兜底，直接标记为 `failed`。

### 5.2 已决项 (CLOSED)
- [x] 传输层复用现有 Inbox WebSocket，不新增 HTTP 接口。
- [x] 推荐话术仅在人工接管会话中生成，未接管会话强制隐藏。
- [x] 情绪/意图/阶段数据源统一从 Snapshot 的 Insight Payload 中提取，不直接读取客户画像实体。
- [x] 异步执行使用 Micronaut 阻塞线程池并正确传播租户上下文。

## 6. 执行记录
[TASK-1-START] 定义 sidebar 聚合契约与 snapshot 持久化模型 [TASK-1-DONE]
[TASK-2-START] 固化低价值消息过滤与双 revision key 规则 [TASK-2-DONE]
[TASK-3-START] 实现事件门控失效矩阵与异步刷新编排 [TASK-3-DONE]
[TASK-4-START] 实现廉价 insight 分析链 [TASK-4-DONE]
[TASK-5-START] 实现 style-only 推荐话术链 [TASK-5-DONE]
[TASK-6-START] 通过 WebSocket 暴露接口与状态事件 [TASK-6-DONE]
[TASK-7-START] Web 端接入 API 与事件驱动刷新 [TASK-7-DONE]
[TASK-8-START] 落地右侧栏 UI 状态机 [TASK-8-DONE]
[TASK-9-START] 补齐观测、日志脱敏与审计 [TASK-9-DONE]
[FLOW-FINAL-REPAIR-START] 修复生命周期钩子闭环与异步执行上下文传播 [FLOW-FINAL-REPAIR-DONE]

## 7. 版本记录
- v1.0.0 (2026-04-22): 初始版本，基于实际实现代码同步。
