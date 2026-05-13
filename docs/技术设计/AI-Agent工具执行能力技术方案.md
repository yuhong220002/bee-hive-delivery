# AI Agent 工具执行能力技术方案

## 1. 目标与需求对齐

- 对应需求文档：（口头需求，暂无独立需求文档）
- 目标摘要：
  1. 构建 **AI Agent 工具执行链路**：让 Agent 在对话过程中根据用户意图自动调用内置工具
  2. 实现 **工具权限控制**：工具需内置到系统中，绑定到 Agent 后才可调用，未绑定的 Agent 无法使用该工具
  3. 首个工具用例：**注册邀请码生成**，当用户表达"注册"/"邀请码"等意图时，Agent 调用工具生成邀请码
- 设计原则：
  - **工具内置化**：工具由开发者编写并注册到系统，不允许运行时动态创建
  - **权限显式绑定**：工具默认不可用，必须通过 `AgentToolGrant` 显式授权给 Agent
  - **LLM 决策、系统执行**：LLM 负责意图识别和决定调用哪个工具，系统负责实际执行
- 非目标摘要：
  - 本期不做前端工具管理页面
  - 本期不做工具运行时动态注册
  - 本期不做工具参数复杂校验（后续按需扩展）

## 2. 现状与复用点

### 2.1 现有模块/服务

| 模块 | 位置 | 说明 |
|------|------|------|
| AiToolDefinition | `com.xiaoyi.aimodel.entity` | 工具定义实体，已有 |
| AiAgentToolGrant | `com.xiaoyi.aimodel.entity` | Agent-工具授权关系，已有 |
| AiAgentToolGrantService | `com.xiaoyi.aimodel.service` | 授权管理服务，已有 |
| AgentExecutionService | `com.xiaoyi.aimodel.service` | Agent 执行服务，需改造 |
| InviteCodeService | `com.xiaoyi.site.service` | 邀请码生成服务，已有 |
| LangChain4j | `build.gradle` | 1.12.2 版本，已引入 |

### 2.2 可复用能力

- ✅ `AiToolDefinition` + `AiToolDefinitionService`：工具元信息管理
- ✅ `AiAgentToolGrant` + `AiAgentToolGrantService`：Agent-工具授权关系管理
- ✅ `InviteCodeService.generateCodes()`：邀请码生成逻辑（24小时内复用同一码）
- ✅ `AiInvokeService`：现有模型调用能力（无工具时降级使用）

### 2.3 依赖缺失

| 依赖 | 状态 | 说明 |
|------|------|------|
| `langchain4j:1.12.2` | ❌ 缺失 | 包含 `AiServices` 和 `@Tool` 注解支持 |
| `langchain4j-core:1.12.2` | ✅ 已有 | 核心类型 |
| `langchain4j-open-ai:1.12.2` | ✅ 已有 | OpenAI 兼容调用 |

## 3. 方案总览

- 一句话方案：**新增 ToolRegistry 管理内置工具实例，改造 AgentExecutionService 在运行时根据 AgentToolGrant 加载授权工具，通过 LangChain4j AiServices 实现 Tool Calling 自动执行链路。**
- 架构分层：
  ```
  ┌─────────────────────────────────────────────────────┐
  │                    工具目录层                         │
  │  xy_ai_tool_definition                              │
  │  - 系统知道有哪些工具（元信息）                         │
  └─────────────────────────────────────────────────────┘
                           ↓
  ┌─────────────────────────────────────────────────────┐
  │                    工具实现层                         │
  │  ToolRegistry                                       │
  │  - toolCode → Java 工具实例的映射                     │
  │  - 实际的执行逻辑在这里                                │
  └─────────────────────────────────────────────────────┘
                           ↓
  ┌─────────────────────────────────────────────────────┐
  │                    权限绑定层                         │
  │  xy_ai_agent_tool_grant                             │
  │  - Agent 被授权了哪些 tool                            │
  │  - 运行时只加载授权的 tool                             │
  └─────────────────────────────────────────────────────┘
                           ↓
  ┌─────────────────────────────────────────────────────┐
  │                    执行引擎层                         │
  │  AgentExecutionService                              │
  │  - 查询授权 → 加载工具 → AiServices 执行               │
  └─────────────────────────────────────────────────────┘
  ```
- 影响面：
  - `build.gradle`：新增 `langchain4j` 依赖
  - `aimodel` 模块：新增 `ToolRegistry` + 工具实现类
  - `AgentExecutionService`：改造支持 Tool Calling
- 关键取舍：
  - 选择 LangChain4j `AiServices` + `@Tool` 方案，而非 Prompt 约定 + 后处理器方案，因为更稳定且后续扩展性好
  - 选择 `ToolRegistry` Bean 容器管理工具实例，而非每次请求实例化，因为工具应该是无状态的单例
  - 无工具授权时降级到现有 `AiInvokeService` 简单调用，保持向后兼容

## 4. 详细设计

### 4.1 模块/服务边界

```
aimodel 模块
├── entity:     AiToolDefinition, AiAgentToolGrant（已有）
├── repository: AiToolDefinitionRepository, AiAgentToolGrantRepository（已有）
├── service:    AiToolDefinitionService, AiAgentToolGrantService（已有）
├── service:    AgentExecutionService（改造）
├── tools:      ToolRegistry（新增）
└── tools.impl: InviteCodeTool, ...（新增，工具实现）

site 模块
└── service:    InviteCodeService（复用，不改动）
```

### 4.2 新增组件设计

#### 4.2.1 ToolRegistry（工具注册中心）

**职责**：管理所有内置工具实例，提供 toolCode → 实例的映射

```
位置: com.xiaoyi.aimodel.tools.ToolRegistry

依赖注入: 所有 @ToolImplementation 标注的 Bean

核心方法:
  - Optional<Object> getByToolCode(String toolCode)
  - List<Object> getByToolCodes(List<String> toolCodes)
  - Set<String> getAllToolCodes()

数据结构:
  Map<String, Object> toolInstances
    "generate_invite_code" → InviteCodeTool 实例
```

#### 4.2.2 ToolImplementation 注解（新增）

**职责**：标识一个 Bean 是工具实现，自动注册到 ToolRegistry

```
位置: com.xiaoyi.aimodel.tools.ToolImplementation

属性:
  - String value()  // toolCode，必须与 xy_ai_tool_definition.tool_code 一致

示例:
  @ToolImplementation("generate_invite_code")
  @Singleton
  public class InviteCodeTool { ... }
```

#### 4.2.3 InviteCodeTool（邀请码工具实现）

**职责**：封装邀请码生成逻辑，供 LLM 调用

```
位置: com.xiaoyi.aimodel.tools.impl.InviteCodeTool

依赖: InviteCodeService

方法:
  @Tool("生成网站注册邀请码。当用户提到注册、邀请码、注册码、开通账号等意图时调用。")
  public String generateInviteCode()

逻辑:
  1. 调用 inviteCodeService.generateCodes("ai-agent")
  2. 24小时内返回同一个码（模块内已实现）
  3. 格式化返回：邀请码 + 有效期

补充约束：
  - 工具实现类可内置 `prompt instruction`，用于声明该工具的专属提示词规则。
  - `InviteCodeTool` 需内置“邀请码必须以工具实时结果为准、禁止复述历史旧邀请码、回复中必须说明有效期”等规则。
  - 这些 instruction 不落数据库表，只存在于工具代码中。
```

### 4.3 AgentExecutionService 改造

**新增流程**：

```
execute(AgentExecutionRequest request)
    ↓
1. 获取 Agent 和 Persona 配置（现有逻辑不变）
    ↓
2. 查询工具授权
   grants = agentToolGrantService.listEnabledByAgent(agentId)
    ↓
3. 判断执行路径
   if (grants.isEmpty() || !isToolCallSupported(modelCode)) {
       → 走现有 AiInvokeService 简单调用（降级）
   } else {
       → 走 Tool Calling 路径
   }
    ↓
4. Tool Calling 路径:
   a. toolRegistry.getByToolCodes(grantedToolCodes) → 工具实例列表
   a.1 toolRegistry.getPromptInstructionsByToolCodes(grantedToolCodes) → 已授权工具的 prompt instruction 列表
   b. 构建 ChatModel（复用现有 provider/auth 机制）
   c. 构建结构化消息：
        - `SystemMessage`：persona system prompt + 已授权工具硬规则 + 业务上下文
        - `UserMessage/AiMessage`：脱敏后的有限历史消息
        - 当前输入：最后一条 `UserMessage`
   d. Tool Calling 路径通过 `AiServices.builder()`
         .chatModel(chatModel)
         .systemMessage(systemMessage)
         .chatMemory(prefilledHistory)
         .tools(工具实例列表)
         .build()
   e. 调用 LLM，自动处理 tool call 循环
   f. 返回最终回复
```

**模型选择**：继承 Agent binding 的 `modelCode`，复用现有 `AiInvokeService` 的 provider/auth 解析机制

**错误处理**：
- 普通问答场景：工具执行失败时，捕获异常并降级到无工具模式
- 强依赖工具场景（如 `generate_invite_code`）：若工具未授权、模型不支持 tool call、运行时工具缺失或工具执行失败，必须安全失败，直接返回固定失败文案，禁止降级到自由生成

**历史消息约束**：
- 历史消息中的邀请码、注册码等敏感工具产物必须先脱敏，再进入模型上下文
- 历史中出现过的邀请码一律不得作为当前回复候选结果，只允许输出本轮工具返回值

### 4.4 数据模型

#### xy_ai_tool_definition（已有，无需修改）

| 字段 | 类型 | 说明 |
|------|------|------|
| tool_code | VARCHAR(64) | 工具编码，与 ToolRegistry key 对应 |
| tool_name | VARCHAR(128) | 显示名称 |
| description | TEXT | 工具描述，传给 LLM |
| input_schema | TEXT | 参数 JSON Schema |
| risk_level | VARCHAR(16) | LOW/MEDIUM/HIGH |
| side_effect | BOOLEAN | 是否有副作用 |
| status | VARCHAR(16) | ENABLED/DISABLED |

#### xy_ai_agent_tool_grant（已有，无需修改）

| 字段 | 类型 | 说明 |
|------|------|------|
| agent_id | VARCHAR(36) | 哪个 Agent |
| tool_code | VARCHAR(64) | 授权哪个工具 |
| status | VARCHAR(16) | ENABLED/DISABLED |
| constraints | TEXT | 可选约束条件 |

#### 初始数据

```sql
-- 邀请码工具定义
INSERT INTO xy_ai_tool_definition (
    id, tenant_id, tool_code, tool_name, risk_level, 
    side_effect, input_schema, status, description, 
    created_time, updated_time
) VALUES (
    'tool-generate-invite-code',
    'SYSTEM',
    'generate_invite_code',
    '生成注册邀请码',
    'LOW',
    true,
    '{"type":"object","properties":{},"required":[]}',
    'ENABLED',
    '当用户表达注册、获取邀请码意图时调用此工具，生成24小时有效的邀请码',
    NOW(),
    NOW()
);
```

### 4.5 API 契约

无新增 API，复用现有：

| API | 方法 | 路径 | 说明 |
|-----|------|------|------|
| 查询工具定义 | GET | /api/v1/ai/tools | 列出所有可用工具 |
| 查询 Agent 工具授权 | GET | /api/v1/ai/agents/{agentId}/tool-grants | 查看授权 |
| 设置 Agent 工具授权 | PUT | /api/v1/ai/agents/{agentId}/tool-grants | 批量设置 |
| 删除 Agent 工具授权 | DELETE | /api/v1/ai/agents/{agentId}/tool-grants/{toolCode} | 取消授权 |

### 4.6 安全/权限/审计

- 鉴权方式：现有 JWT 鉴权不变
- 权限校验点：
  - 工具只有被授权给 Agent 才会传给 LLM（未授权 = LLM 不知道 = 无法调用）
  - `AiToolDefinition` 写操作要求 system tenant
  - `AiAgentToolGrant` 操作要求当前租户匹配
- 审计记录：
  - 工具调用日志：`agentId + toolCode + 执行结果`
  - 结构化日志字段：`toolsGranted=[], toolsCalled=[]`

### 4.7 可靠性

- 幂等策略：邀请码生成本身幂等（24小时内返回同一码）
- 重试策略：LLM 调用失败使用现有重试机制
- 降级/兜底：
  - 无工具授权 → 降级到简单 LLM 调用
  - 工具执行异常 → 返回友好错误提示，不中断对话
  - 模型不支持 Tool Call → 降级到简单 LLM 调用

### 4.8 可观测性

- 日志：
  - `agent execution with tools agentId={} tools={} modelCode={}`
  - `tool execution started toolCode={} agentId={}`
  - `tool execution completed toolCode={} result={}`
- 指标：
  - `agent_tool_execution_total{tool_code, status}`
  - `agent_tool_execution_duration_seconds{tool_code}`
- 告警：工具执行连续失败 N 次触发告警

## 5. 上线策略

- 灰度/开关：无需灰度，工具能力通过 `AgentToolGrant` 显式开启
- 回滚：移除 `AgentToolGrant` 记录即可关闭工具能力

## 6. 任务拆解（仅追加）

### TASK-1：补充 langchain4j 依赖

- [✓] `build.gradle` 新增 `implementation 'dev.langchain4j:langchain4j:1.12.2'`
- [✓] 验证：`./gradlew dependencies | grep langchain4j`

### TASK-2：新增 ToolImplementation 注解

- [✓] 创建 `com.xiaoyi.aimodel.tools.ToolImplementation` 注解
- [✓] 属性：`String value()` 表示 toolCode

### TASK-3：新增 ToolRegistry

- [✓] 创建 `com.xiaoyi.aimodel.tools.ToolRegistry`
- [✓] 启动时收集所有 `@ToolImplementation` Bean
- [✓] 提供 `getByToolCode()` 和 `getByToolCodes()` 方法
- [✓] 单元测试

### TASK-4：实现 InviteCodeTool

- [✓] 创建 `com.xiaoyi.aimodel.tools.impl.InviteCodeTool`
- [✓] 注入 `InviteCodeService`
- [✓] 实现 `@Tool` 方法 `generateInviteCode()`
- [✓] 单元测试

### TASK-5：改造 AgentExecutionService

- [✓] 注入 `ToolRegistry`
- [✓] 新增 `executeWithToolSupport()` 方法
- [✓] 新增 `isToolCallSupported()` 判断
- [✓] 修改 `execute()` 方法增加分支逻辑
- [✓] 单元测试

### TASK-6：插入工具初始数据

- [✓] 编写 SQL 插入 `generate_invite_code` 工具定义
- [✓] 验证数据正确性

### TASK-7：集成测试

- [✓] 编写集成测试：有授权时调用工具
- [✓] 编写集成测试：无授权时降级
- [✓] 编写集成测试：工具执行异常时降级
- [✓] 全量回归：`./gradlew test`

### 执行顺序约束

```
TASK-1 → TASK-2 → TASK-3 → TASK-4 → TASK-5 → TASK-6 → TASK-7
```

## 7. 测试策略与用例

### 最小测试集

1. ToolRegistry：注册 + 按 toolCode 获取
2. InviteCodeTool：调用生成邀请码
3. AgentExecutionService：有授权时走 Tool Calling 路径
4. AgentExecutionService：无授权时降级

### 关键边界用例

| 场景 | 预期行为 |
|------|----------|
| Agent 无工具授权 | 降级到简单 LLM 调用 |
| Agent 有授权但模型不支持 Tool Call | 降级到简单 LLM 调用 |
| 工具执行抛异常 | 捕获异常，降级到无工具模式 |
| toolCode 在 Registry 中不存在 | 跳过该 tool，日志 warn |
| 用户说"我要注册" | LLM 调用 generate_invite_code，返回邀请码 |
| 用户说"你好" | 不调用工具，正常对话 |

### 验证步骤

```bash
cd apps/server && ./gradlew test
```

## 8. 风险与未决项

- [RISK] 模型需支持 Function Calling（GPT-4/GLM-4/Claude-3 等主流模型均支持）
- [RISK] API Key 获取需复用现有 `AiProviderAuth` 机制，需验证兼容性
- [OPEN] 工具执行超时如何处理？建议：设置 30s 超时，超时返回错误提示
- [OPEN] 是否需要工具调用次数限制？建议：后续按需扩展

## 9. 执行记录（文末，且仅追加）

| 日期 | 任务/变更 | 测试/验证 | 遗留/风险 |
| 2026-04-03 | [TASK-1-START] 补充 langchain4j 依赖并验证 [TASK-1-DONE] | `./gradlew dependencies | grep langchain4j` 命中 `dev.langchain4j:langchain4j:1.12.2` | 无 |
| 2026-04-03 | [TASK-2-START] 新增 `ToolImplementation` 注解 [TASK-2-DONE] | 编译通过（包含后续全量 `./gradlew test`） | 无 |
| 2026-04-03 | [TASK-3-START] 新增 `ToolRegistry` 并补单测 [TASK-3-DONE] | `./gradlew test --tests "com.xiaoyi.aimodel.ToolRegistryTest"` 通过 | 无 |
| 2026-04-03 | [TASK-4-START] 实现 `InviteCodeTool` 并补单测 [TASK-4-DONE] | `./gradlew test --tests "com.xiaoyi.aimodel.InviteCodeToolTest"` 通过 | 无 |
| 2026-04-03 | [TASK-5-START] 改造 `AgentExecutionService` 支持 Tool Calling + 降级 [TASK-5-DONE] | `./gradlew test --tests "com.xiaoyi.aimodel.AgentExecutionServiceTest"` 通过 | 无 |
| 2026-04-03 | [TASK-6-START] 新增工具初始化 SQL [TASK-6-DONE] | 迁移文件落地：`V20260403_03__insert_generate_invite_code_tool.sql`，并通过 `./gradlew build` | 无 |
| 2026-04-03 | [TASK-7-START] 补齐集成测试与全量回归 [TASK-7-DONE] | `./gradlew test --tests "com.xiaoyi.aimodel.AgentExecutionServiceIntegrationTest"` + `./gradlew test` 通过 | 无 |

## 10. 版本记录

| 版本 | 日期 | 修改人 | 修改内容 |
|------|------|--------|----------|
| v1.0 | 2026-04-03 | AI | 初版：基于第一性原理设计工具执行能力技术方案 |
