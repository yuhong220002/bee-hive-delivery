# site 后端挂接接口分析

> 说明：
> - 本文档只基于当前 worktree 中 `apps/site` 与 `apps/server` 现有代码分析，不引用其它官网需求/技术文档作为前提。
> - 本轮目标是先确认“site 现在哪些功能需要挂后端、当前分支是否满足这些需求、哪些地方需要修改”。
> - 本文档不直接推进代码实现；可执行任务拆解将在下一步追加到本文档中。

## 1. 目标与范围

- 目标：
  - 基于当前 `apps/site` 代码，梳理所有需要后端承接的站点功能与接口清单。
  - 基于当前 `apps/server` 未提交改动，判断这些接口与业务规则是否真正满足需求。
  - 用第一性原理拆解“现在能不能用”“为什么不能用”“下一步该补什么”。
- 需求边界：
  - 已确认需求 1：需要短信验证码模块。
  - 已确认需求 2：需要注册邀请码逻辑，邀请码有效期 24 小时，且在有效期内重复申请邀请码应返回同一个。
  - 已确认需求 3：测试覆盖率目标需大于 80%。
  - 已确认需求 4：短信接口需要防刷，且前端与后端都要做。
  - 当前判断：除上述 4 条外，暂不额外扩展需求。
- 非目标：
  - 不在本文件中冻结 UI 方案。
  - 不在本文件中引入灰度、历史数据回填、兼容层和迁移方案。
  - 不在本文件中直接改代码。

## 2. 分析范围与已读代码

- `apps/site`
  - `src/pages/Trial.tsx`
  - `src/pages/Partner.tsx`
  - `src/components/layout/AIChatbot.tsx`
  - `src/lib/api.ts`
- `apps/server`
  - `src/main/java/com/xiaoyi/site/**`
  - `src/test/java/com/xiaoyi/site/**`
  - `src/main/java/com/xiaoyi/common/filter/TenantHeaderFilter.java`
  - `src/main/java/com/xiaoyi/user/entity/User.java`
  - `build.gradle`

## 3. 站点需要后端承接的功能清单

按第一性原理，只有“用户动作完成后，结果必须被服务端验证、持久化、分发或生成”的功能，才算真正需要挂后端。基于当前 `apps/site` 代码，结论如下。

### 3.1 Trial 免费试用注册页 —— 已明确需要后端

文件：`apps/site/src/pages/Trial.tsx`

当前前端已经明确依赖以下 4 个接口：

| 功能 | 方法 | 路径 | 当前前端请求体 | 当前前端期望响应 |
| --- | --- | --- | --- | --- |
| 邀请码预校验 | POST | `/api/auth/invite/verify` | `{ inviteCode }` | `ApiResponse`；`code === 0` 视为成功，失败时可读 `message` |
| 发送短信验证码 | POST | `/api/auth/sms/send` | `{ phone }` | `ApiResponse`；HTTP 2xx 且 `code === 0` 视为成功 |
| 短信验证码预校验 | POST | `/api/auth/sms/verify` | `{ phone, code }` | `ApiResponse`；`code === 0` 视为成功，失败时可读 `message` |
| 注册 | POST | `/api/auth/register` | 页面当前提交 `{ phone, smsCode, password, inviteCode }`；服务端兼容 `companyName/name` 缺省并自动补默认值 | 2xx 视为成功；失败时可读 `message` |

当前前端交互含义：
- 用户先输入手机号，点击发送验证码。
- 用户输入 6 位验证码后，页面会自动实时校验。
- 用户输入 6 位邀请码后，页面会自动实时校验。
- 所有校验通过后提交注册。

结论：
- `Trial` 是当前站点里**唯一已经明确完成前后端接口对接设计**的页面。
- 但“已对接”不代表“已正确实现”，后文会单独分析其缺口。

### 3.2 Partner 分销合作申请页 —— 已接真实后端接口

文件：`apps/site/src/pages/Partner.tsx`

当前页面包含完整申请表单：
- `company`
- `contact`
- `phone`
- `resource`

当前提交行为：
- 前端调用 `POST /api/auth/partner/apply`
- 服务端已新增 partner application 持久化链路

从业务语义反推：
- 页面文案写的是“提交申请”“1-3 个工作日审核”“我们会在 1-3 个工作日内与您联系”，这类语义天然要求后端持久化和后续处理。

当前已落地接口：

| 功能 | 方法 | 路径 | 建议请求体 |
| --- | --- | --- | --- |
| 提交分销合作申请 | POST | `/api/auth/partner/apply` | `{ company, contact, phone, resource }` |

结论：
- `Partner` 已不再是后端缺口，当前需关注的是校验、持久化和测试覆盖是否与文档一致。

### 3.3 AIChatbot 浮窗客服 —— 业务上可能需要后端，当前是纯本地 mock

文件：`apps/site/src/components/layout/AIChatbot.tsx`

当前行为：
- 问答数据来自本地常量 `CHATBOT_QA`
- `send()` 中使用 `setTimeout(600)` 模拟回复
- 没有任何接口调用

从第一性原理判断：
- 如果这个浮窗只是静态 FAQ 助手，则不需要后端。
- 如果它被定位为“真实 AI 客服”或“在线咨询入口”，则至少需要一个问答接口，可能还需要会话持久化与留资能力。

当前结论：
- 它**不是当前已确认需求中的阻塞项**。
- 但它是一个潜在的后端挂接点，应在任务拆解阶段显式确认是否纳入本轮。

### 3.4 其它页面 —— 当前不需要后端

经检索，`Home`、`Features`、`Solutions`、`Cases`、`About` 等页面当前都是静态内容或跳转入口，不存在必须由服务端承接的当前功能。

## 4. 当前分支在 server 端已实现的接口与能力

### 4.1 已新增的 site 模块能力

当前 `apps/server/src/main/java/com/xiaoyi/site/**` 已包含：

- Controller
  - `SiteAuthController`
  - `InviteCodeController`
- Service
  - `SmsService`
  - `InviteCodeService`
  - `RegistrationService`
- Repository
  - `SmsVerificationCodeRepository`
  - `InviteCodeRepository`
  - `GlobalUserRepository`
- Entity
  - `SmsVerificationCode`
  - `InviteCode`
- 测试
  - `SmsServiceTest`
  - `InviteCodeServiceTest`
  - `RegistrationServiceTest`
  - `SiteAuthControllerTest`
  - `InviteCodeControllerTest`

### 4.2 当前已落地的接口

| 功能 | 方法 | 路径 | 当前状态 |
| --- | --- | --- | --- |
| 发送短信验证码 | POST | `/api/auth/sms/send` | 已实现 |
| 短信验证码校验 | POST | `/api/auth/sms/verify` | 已实现 |
| 邀请码校验 | POST | `/api/auth/invite/verify` | 已实现 |
| 注册 | POST | `/api/auth/register` | 已实现 |
| 生成邀请码 | POST | `/api/admin/v1/invite-codes/generate` | 已实现 |
| 查询邀请码列表 | GET | `/api/admin/v1/invite-codes` | 已实现 |
| 禁用邀请码 | PATCH | `/api/admin/v1/invite-codes/{id}/disable` | 已实现 |

### 4.3 当前已落地的业务规则

- 短信发送频率限制：60 秒冷却。
- 短信每日发送上限：10 次。
- 邀请码过期时间：24 小时。
- 邀请码重复申请复用：同一 `createdBy` 下，如果存在 `UNUSED` 且 `expiresAt > now` 的邀请码，则直接返回当前有效邀请码。
- 注册时会：
  - 校验短信验证码
  - 校验邀请码
  - 校验手机号是否已注册
  - 创建 tenant 和 user
  - 生成 JWT

### 4.4 当前建议的短信防刷默认规则

在未补充更细产品规则前，默认按“前端弱约束 + 后端强约束”落地：

- 前端弱约束：
  - 点击“发送验证码”后立即进入 loading，禁止并发重复点击。
  - 发送成功后进入 60 秒倒计时，倒计时内按钮禁用。
  - 手机号格式不合法时禁止发送。
  - 若后端返回限流/风控错误，前端必须展示明确错误提示。
- 后端强约束：
  - 单手机号 60 秒内最多发送 1 次。
  - 单手机号单日最多发送 10 次。
  - 同一来源（默认按 IP 维度）短时间内请求多个不同手机号时，必须触发额外限流。
  - 同一来源的高频失败请求，应进入更严格冷却窗口。
  - 防刷规则必须以后端判断为准，不能只依赖前端倒计时。
- 当前状态判断：
  - 前端：`Trial.tsx` 已有 loading、倒计时和按钮禁用基础能力。
  - 后端：当前已覆盖手机号维度冷却/日限额与来源维度限流。

### 4.5 当前临时验证码约束

- 在正式短信通道未接入前，服务端固定调试验证码为 `123456`。
- 当前 `Trial` 页也已同步按 6 位验证码输入与预校验。
- 当前正式随机验证码也已统一为 6 位。
- `123456` 仅作为未接短信供应商时的临时固定调试码保留。

## 5. 需求满足度判断（第一性原理）

### 5.1 需求：需要短信验证码模块

**判断：已满足，当前剩余风险主要是临时固定调试码尚未下线。**

满足的部分：
- `SmsService`、`SmsVerificationCode`、`SmsVerificationCodeRepository`、`/api/auth/sms/send`、`/api/auth/sms/verify` 都已存在。
- 发送、保存、基础限流、基础测试都已具备。

不满足的部分：
- 当前验证码固定调试码与正式短信码并存，属于临时过渡方案。
- 当前防刷需要继续通过真实流量与代理头环境验证来源维度规则是否符合部署环境。

证据链：
- `Trial.tsx` 当前在用户输入 6 位验证码后才触发 `/api/auth/sms/verify`。
- `SmsService` 已拆成 `previewCode()` 与 `consumeCode()` 两个语义。
- `SmsService` 当前固定调试码为 `123456`，可绕过随机验证码长度问题。
- `SmsService.sendCode()` 生成的正式随机码已统一为 6 位。

结论：
- 当前分支已打通“预校验不消费、注册时消费”的主链路，且验证码长度已统一为 6 位。

### 5.2 需求：邀请码 24 小时有效，且有效期内重复申请返回同一个

**判断：部分满足。**

满足的部分：
- `InviteCodeService` 把有效期设为 `24h`。
- `generateCodes()` 会优先复用当前 `createdBy` 下仍然有效且未使用的邀请码。
- `InviteCodeServiceTest` 已覆盖“24 小时有效”和“重复申请复用”的基本行为。

不满足/不稳的部分：
- 当前实现已按认证主体生成/复用邀请码，不再硬编码 `admin`。
- 当前生成/复用逻辑已经收敛成“同一主体只返回一个有效邀请码”。
- `expiresAt == null` 不再被当成有效邀请码。
- 当前代码已经去掉 `count` 字段；从现有代码证据看，`count` 属于早期接口残留，而不是已确认需求的一部分。
- 当前接口语义已明确收敛为“按申请主体获取/复用单个有效邀请码”。

结论：
- 这条需求已经有实现雏形，但还没有被收敛成**稳定、精确定义、并发安全**的规则。

### 5.4 响应格式基线

**判断：已满足。**

事实：
- site 模块 controller 已统一改为仓库基线 `ApiResponse<T>`。
- 旧 `SiteResponse` 已删除。
- `Trial.tsx` 已按 `data.code === 0` 解析成功响应。

结论：
- site 模块不再保留额外的响应协议特例，接口契约与仓库基线保持一致。

### 5.3 需求：测试覆盖率 > 80%

**判断：后端 site 模块已满足，前端自动化测试仍缺失。**

事实：
- `apps/server/build.gradle` 已新增 Jacoco、coverage report 和 fail-under 门禁。
- `./gradlew check` 已可通过 `com.xiaoyi.site` 范围下的 >80% coverage 校验。
- `apps/site` 侧仍然没有前端测试文件。

进一步从测试内容判断：
- 后端已覆盖短信预校验/消费分离、邀请码复用、Partner 提交、coverage 门禁。
- `RegistrationServiceTest` 仍以 mock 为主，不能替代真实数据库并发或实体自动 update 场景下的集成验证。
- 当前仍缺少：
  - 前端 Trial / Partner 自动化测试
  - 数据库层面的并发 / 唯一约束集成测试
  - 真实代理头环境下的来源限流验证

结论：
- `apps/server` 的 `site` 范围覆盖率门禁已经落地并可通过，但全链路自动化测试仍未完整覆盖。

## 6. 当前分支必须修改的问题

下面这些问题不是“优化项”，而是按第一性原理拆出来的**必须修改项**。

### 6.1 短信验证码语义错误

问题：
- `/api/auth/sms/verify` 被前端当成“只读预校验”。
- 后端却把它实现成“校验成功后立即消费验证码”。

为什么必须改：
- 用户一旦按照正常页面流程操作，注册就会失败。
- 这不是边角 case，而是主路径错误。

### 6.1.1 短信防刷规则还不完整

问题：
- 当前前端倒计时只能防误触，不能防接口绕过。
- 当前后端只有“单手机号冷却 + 单手机号日上限”，缺少来源维度防刷。

为什么必须改：
- 只按手机号限流，攻击者可以不断更换手机号绕过。
- 只靠前端限制，脚本直接调用接口即可绕过。
- 短信接口属于高成本接口，必须以后端规则为最终裁决。

### 6.2 邀请码占用不是原子操作

问题：
- 当前风险已从“普通读改写占用”收敛为“数据库 claim + 事务边界是否满足真实并发环境验证”。

为什么必须改：
- 当前代码已改成原子 claim，但仍需用数据库级测试验证并发下只有一个请求能成功。

### 6.3 手机号唯一性只靠应用层预检查

问题：
- 当前只通过 `GlobalUserRepository.existsByPhone(phone)` 做预检查。
- 预检查仍然存在，但现在还需要确认数据库唯一约束和 migration 在真实环境都能按预期执行。

为什么必须改：
- 并发请求下，同一手机号可能跨租户重复注册成功。
- 这会直接破坏手机号唯一注册的业务语义。

### 6.4 Partner 页面已接后端，但仍需补前端自动化测试

问题：
- `Partner.tsx` 已接 `/api/auth/partner/apply`，但前端还没有自动化测试去覆盖失败态和错误提示。

为什么必须改：
- 当前功能已接后端，下一步重点不再是“有没有接口”，而是“失败态是否稳定、提示是否与服务端错误语义一致”。

### 6.5 覆盖率目标没有落地机制

问题：
- 当前没有 coverage 工具、没有门禁、没有报告、没有阈值。

为什么必须改：
- “测试覆盖率 >80%”是明确要求，但当前仓库没有任何机制去保证这条要求被满足。

## 7. 当前分支可以保留的部分

这些部分不是问题本身，可以作为后续实现的基础：

- `Trial.tsx` 已经把后端接口边界显式化。
- `SmsService.sendCode()` 的冷却与日限额思路可复用。
- `InviteCodeService.generateCodes()` 已经有“24h 内复用”基础骨架。
- `Trial.tsx` 里发送验证码的 loading / disabled 处理比之前更合理。
- `site` 模块的 controller / service / repository / entity / test 骨架已经搭起来，不是从零开始。

## 8. 当前建议的接口总清单

按“site 当前真实需要后端承接的功能”汇总，接口清单如下。

### 8.1 已存在但需要修正语义/正确性的接口

| 功能 | 方法 | 路径 | 当前状态 |
| --- | --- | --- | --- |
| 邀请码预校验 | POST | `/api/auth/invite/verify` | 已存在，需继续确认与发码逻辑的一致性 |
| 发送短信验证码 | POST | `/api/auth/sms/send` | 已存在，基础可用 |
| 短信验证码预校验 | POST | `/api/auth/sms/verify` | 已存在，但语义错误 |
| 注册 | POST | `/api/auth/register` | 已存在，但主链路和并发正确性不足 |

### 8.2 已存在的后台邀请码管理接口

| 功能 | 方法 | 路径 | 当前状态 |
| --- | --- | --- | --- |
| 生成邀请码 | POST | `/api/admin/v1/invite-codes/generate` | 已存在，需确认是否满足真实申请/发码语义 |
| 查询邀请码 | GET | `/api/admin/v1/invite-codes` | 已存在 |
| 禁用邀请码 | PATCH | `/api/admin/v1/invite-codes/{id}/disable` | 已存在 |

### 8.3 当前缺失、但 site 页面已暴露真实业务语义的接口

| 功能 | 方法 | 路径 | 现状 |
| --- | --- | --- | --- |
| 提交分销合作申请 | POST | 待定义 | `Partner.tsx` 仍写 localStorage |

### 8.4 潜在接口（是否纳入本轮待确认）

| 功能 | 方法 | 路径 | 现状 |
| --- | --- | --- | --- |
| AI 客服问答 | 待定义 | 待定义 | `AIChatbot.tsx` 纯本地问答，不属于当前已冻结需求 |

## 9. 风险与未决项

- [RISK] 当前 `Trial` 页虽然已经接后端，但真实主链路对普通验证码会失败。
- [RISK] 当前短信防刷只覆盖手机号维度，无法有效抵御更换手机号的批量请求。
- [RISK] 邀请码的 24h 复用逻辑目前只是“功能存在”，还不是“并发安全且语义精确”的实现。
- [RISK] `User.phone` 已进实体，但没有看到数据库迁移与唯一约束，环境间 schema 漂移风险很高。
- [RISK] `Partner` 页面如果不纳入后端改造，本轮“site 需要挂接后端的功能”就仍然不完整。
- [RISK] 覆盖率 >80% 当前没有任何自动化保障，后续即使补了测试，也无法证明真的达标。
- [OPEN] 邀请码“重复申请返回同一个”是否要求严格单码，还是允许返回当前申请人名下全部未使用有效邀请码列表，需要下一步冻结。
- [OPEN] `AIChatbot` 是否纳入本轮后端化范围，下一步需明确。

## 10. 任务拆解（可执行版）

以下任务按“先修主链路正确性，再补一致性，再补缺失接口，最后建立测试门禁”的顺序拆分。每个任务都要求边界清晰、可单独验收、失败时可局部回退。

### TASK-1：修正 Trial 短信验证码语义，打通真实注册主路径

- 目标：
  - 修复 `Trial` 页 `send -> verify -> register` 主链路对普通验证码必失败的问题。
- 变更边界：
  - `apps/site/src/pages/Trial.tsx`
  - `apps/server/src/main/java/com/xiaoyi/site/controller/SiteAuthController.java`
  - `apps/server/src/main/java/com/xiaoyi/site/service/SmsService.java`
  - 必要时新增/调整相关 DTO 与测试
- 必须完成：
  - 明确 `/api/auth/sms/verify` 的语义：只读预校验，或改为验证凭证换票；二选一并冻结。
  - 保证前端实时校验不会提前消费验证码。
  - 保证注册提交时普通验证码仍然可成功完成最终校验/消费。
  - 补齐前端发送验证码的防刷交互约束：loading、倒计时、错误提示语义一致。
  - 补齐后端短信发送的基础防刷规则：保留手机号维度冷却/日限额，并新增来源维度限流入口。
- 明确不做：
  - 不处理邀请码并发占用。
  - 不处理手机号唯一性约束。
  - 不改 Partner 页面。
- 验收口径：
  - 普通验证码路径 `send -> verify -> register` 可以成功。
  - 错误验证码仍然会在预校验和注册阶段被正确拒绝。
  - 不再出现“前端显示验证码正确，但注册时报验证码错误”的情况。
  - 同一手机号在冷却时间内重复发送会被后端拒绝。
  - 同一来源短时间高频请求不同手机号时会被后端拒绝或进入更严格冷却。
  - 前端能正确展示“发送过于频繁/稍后再试”类错误。

### TASK-2：收敛邀请码 24 小时复用语义，并补齐发码入口的真实约束

- 目标：
  - 让“邀请码有效期 24 小时，效期内重复申请返回同一个”从代码雏形变成精确定义的规则。
- 变更边界：
  - `apps/server/src/main/java/com/xiaoyi/site/controller/InviteCodeController.java`
  - `apps/server/src/main/java/com/xiaoyi/site/service/InviteCodeService.java`
  - `apps/server/src/main/java/com/xiaoyi/site/repository/InviteCodeRepository.java`（如需）
  - 对应测试文件
- 必须完成：
  - 冻结“返回同一个”的语义：是严格单码，还是按申请人只返回当前唯一有效邀请码。
  - 去掉当前 `createdBy = "admin"` 的临时写法，改成真实可解释的申请主体来源。
  - 明确旧数据 `expiresAt == null` 的处理策略，不再让其隐式变成永久有效码。
  - 移除与当前单码语义冲突的 `count` 参数。
- 明确不做：
  - 不处理注册时的邀请码原子占用。
  - 不处理 Partner 接口。
- 验收口径：
  - 同一申请主体在 24 小时内重复申请，返回结果满足已冻结语义。
  - 过期后再次申请，会得到新的邀请码。
  - 测试能覆盖 24 小时复用、过期后新建、无过期旧码处理规则。

### TASK-3：把注册流程收敛为“新租户 + admin User” 的原子注册事务

- 目标：
  - 明确并加固当前注册域模型：site 注册 = 新建 `Tenant` + 新建该租户下的 `User(admin)`。
  - 消除邀请码占用和手机号唯一性上的并发/脏数据风险。
- 变更边界：
  - `apps/server/src/main/java/com/xiaoyi/site/service/RegistrationService.java`
  - `apps/server/src/main/java/com/xiaoyi/site/service/InviteCodeService.java`
  - `apps/server/src/main/java/com/xiaoyi/site/repository/GlobalUserRepository.java`
  - `apps/server/src/main/java/com/xiaoyi/user/entity/User.java`
  - 必要的 repository / test 文件
- 必须完成：
  - 给注册链路补事务边界。
  - 把邀请码占用改成原子 claim，而不是 `verify -> markUsed` 的读改写组合。
  - 明确手机号唯一性的最终裁决点；如果语义是全局唯一，则必须落到数据库级约束或等价原子方案。
  - 在当前“实体自动 update”约定下，保证 `User.phone` 字段与唯一性约束由实体定义承载，不额外引入 SQL 迁移脚本。
- 明确不做：
  - 不扩展 AIChatbot。
  - 不处理前端 UI 样式优化。
- 验收口径：
  - 同一个邀请码并发注册时，只允许一个请求成功。
  - 同一个手机号并发注册时，只允许一个请求成功。
  - 注册任意一步失败，不留下“tenant/user 已创建但邀请码未占用”之类的部分成功数据。
  - 成功注册后，结果仍然是创建新租户和该租户下的 admin `User`。

### TASK-4：为 Partner 页面补齐真实后端接口

- 目标：
  - 把 `Partner.tsx` 从本地 `localStorage` 假实现改成真实后端承接。
- 变更边界：
  - `apps/site/src/pages/Partner.tsx`
  - `apps/server` 新增或扩展 partner/application 模块（路径待定）
  - 对应 DTO、实体、repository、controller、test
- 必须完成：
  - 定义并实现“提交分销合作申请”接口。
  - 前端改为真实调用接口，不再写 `localStorage`。
  - 至少持久化 `company/contact/phone/resource` 四个字段，并保留提交时间。
- 明确不做：
  - 不扩展审核后台。
  - 不接 AI 对话或自动通知。
- 验收口径：
  - Partner 表单成功提交后进入成功态。
  - 服务端能真实保存申请记录。
  - 非法手机号和缺失必填字段在前后端都被正确校验。

### TASK-5：建立测试覆盖率闭环，并把关键链路覆盖提升到可证明 >80%

- 目标：
  - 把“测试覆盖率 >80%”从口头要求变成可执行、可验证的门禁。
- 变更边界：
  - `apps/server/build.gradle`
  - 必要的测试配置文件
  - `apps/server/src/test/java/com/xiaoyi/site/**`
  - 如涉及前端测试，可扩到 `apps/site` 测试配置
- 必须完成：
  - 引入 coverage 工具与报告产物（如 Jacoco）。
  - 增加 fail-under 或等价门禁，明确阈值 >80%。
  - 补齐关键缺失测试：
    - `send -> verify -> register` 主链路
    - 邀请码 24 小时复用与过期新建
    - 邀请码并发占用
    - 同手机号并发注册
    - 注册失败回滚
    - Partner 接口 happy path / validation
- 明确不做：
  - 不追求全仓库一次性覆盖率治理；优先收敛本轮改动模块。
- 验收口径：
  - 覆盖率报告可生成。
  - 门禁阈值生效，低于阈值时构建失败。
  - 本轮改动模块的关键业务路径都有自动化测试保护。

### 任务依赖与推荐执行顺序

| 顺序 | 任务 | 依赖原因 |
| --- | --- | --- |
| 1 | TASK-1 | 先修 Trial 主路径和短信防刷基础规则，否则当前注册链路不可用且短信接口暴露风险 |
| 2 | TASK-2 | 明确邀请码发码/复用语义，避免后续注册和测试目标摇摆 |
| 3 | TASK-3 | 在邀请码语义冻结后再做注册原子事务与唯一性收敛 |
| 4 | TASK-4 | 独立补齐 Partner 后端接口，不阻塞注册主链路 |
| 5 | TASK-5 | 最后统一补测试与 coverage 门禁，验证前四项结果 |

### 推荐分批提交策略

- 批次 A：`TASK-1`
- 批次 B：`TASK-2 + TASK-3`
- 批次 C：`TASK-4`
- 批次 D：`TASK-5`

这样拆分的好处是：
- 每批都有清晰验收目标。
- 任一批次失败时，回滚范围可控。
- 覆盖率门禁放在最后，不会阻碍前面的问题定位，但最终又能反过来锁住质量。

## 11. 执行记录（文末，且仅追加）

| 日期 | 任务/变更 | 测试/验证 | 遗留/风险 |
| --- | --- | --- | --- |
| 2026-04-01 | 新增 `site 后端挂接接口分析` 文档，基于当前 `apps/site` 与 `apps/server` 代码收敛站点需要的后端接口清单与缺口判断 | 已逐一核对 `Trial.tsx`、`Partner.tsx`、`AIChatbot.tsx`、`apps/server/src/main/java/com/xiaoyi/site/**`、相关测试与 `build.gradle` | 文档仅完成分析，任务拆解与代码实施待下一步追加 |
| 2026-04-01 | 追加可执行任务拆解，按主链路正确性、邀请码语义、注册原子性、Partner 接口、覆盖率门禁五个任务分批规划 | 任务边界已按当前代码依赖关系做串行排序与验收口径约束 | 尚未开始代码实施，AIChatbot 是否纳入本轮仍待确认 |
| 2026-04-01 | 补充短信接口前后端防刷默认规则，并并入 TASK-1 验收边界 | 已将防刷要求落到需求边界、当前规则、必改项、任务验收和风险清单 | 来源维度默认按 IP 处理，若后续有网关/代理约束需再细化 |
| 2026-04-01 | 根据最新实现回填文档，补充固定调试验证码 `123456`、Partner 已接真实后端、coverage 门禁已落地等当前状态 | 已对照当前 `apps/site` / `apps/server` 实现与 review 结论复核文档口径 | 正式短信验证码长度仍未最终冻结，当前仍属临时过渡态 |
| 2026-04-01 | 修复正式短信验证码长度、移除邀请码生成接口 `count` 伪语义，并将 site controller 统一到 `ApiResponse` | 已对照最新代码更新文档口径，并准备执行完整构建与测试验证 | 固定调试码 `123456` 仍为临时方案，待正式短信接入后下线 |

## 12. 版本记录

| 版本 | 日期 | 修改人 | 修改内容 |
| --- | --- | --- | --- |
| v1.0 | 2026-04-01 | Codex | 新增独立技术文档，基于当前代码梳理 site 需要挂接到后端的功能接口清单与实现缺口 |
| v1.1 | 2026-04-01 | Codex | 追加有边界的可执行任务拆解与推荐执行顺序 |
| v1.2 | 2026-04-01 | Codex | 补充短信接口前后端防刷默认规则，并纳入任务拆解 |
| v1.3 | 2026-04-01 | Codex | 根据最新实现回填文档，修正文档与代码漂移项 |
| v1.4 | 2026-04-01 | Codex | 根据最新修复更新验证码长度、邀请码生成接口语义与统一响应格式结论 |
