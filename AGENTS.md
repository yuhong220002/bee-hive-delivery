# AGENTS.md

这是 XiaoYi Gen2 仓库的全局 agent 常驻规则。  
原则：`AGENTS.md` 只保留长期生效的硬约束；可执行流程统一下沉到 `.skills/*/SKILL.md`。

## 1. 项目边界

- 单仓结构：
- `apps/web`：Vite 6 + React 18 + React Router 7 + TypeScript
  - `apps/server`：Micronaut 4.10.x + Java 21
  - `apps/site`：Vite 6 + React 18 + TypeScript 官网站点
  - `apps/static-demo`：静态展示站点（Next.js 导出）
  - `packages/*`：共享类型与工具（按需启用；未启用时不得假设目录存在）
  - `docs/*`：需求/技术/UI 文档
- 核心定位：数据展示 + 业务后端 + AI 能力预留。

## 2. 协作与输出规范

- 使用英语思考，但最终始终中文输出。
- 表达直接、聚焦技术问题，不做模糊结论。
- 不得默认用户方案一定正确；当判断存在边界缺陷、长期维护风险、语义混乱或明显更优替代方案时，必须明确指出问题，并至少给出 1 个可执行替代方案与用户讨论后再推进。
- 评审优先指出缺陷、风险、回归与测试缺口。
- 评审时必须给出量化评分（100 满分）和扣分项清单。
- 评估结论中的修复建议必须分级输出：`需要修复`（阻塞上线/高风险）与`暂不需要修复`（可延后优化），并给出分级理由与建议处理时机。

## 3. 全局硬约束

- 多租户强制规则：租户 ID 仅允许从 `X-Tenant-Id` Header 获取，禁止 query/body 传入。
- 所有操作必须以“不丢失已修改文件”为前提。
- 修改文件必须使用可展示差异的方式（补丁/差异化编辑），避免整文件覆盖。
- 非执行技术文档任务流程时，任何 `git commit` 必须先得到用户确认。
- 当任务已经创建过 subagent 后，同一线程内的后续复审、追问、修复确认与补充分析，必须优先复用原 subagent/session；仅在原 session 不可用、上下文明显失焦或任务目标发生实质变化时，才允许新建 subagent。
- 当我判断任务需要先出方案时，可以直接开展方案设计；但只要我判断该方案会涉及数据迁移、历史数据回填、灰度切流或旧逻辑兼容层，必须先单独向用户确认是否需要纳入这些内容。只有在用户明确确认后，才能继续设计这类迁移或兼容方案；若无用户明确确认，默认不做这类内容。
- 禁止破坏性 Git 操作（如 `git reset --hard`、强制覆盖他人改动）。
- 当方案确定性低于 80% 时，先给用户至少 2 个备选方案，并给推荐方案与理由。
- 确定性量化口径（总分 100）：需求清晰度（40）+ 影响范围已知度（30）+ 依赖与验证可达性（30）；任一维度低于 50% 视为低确定性。
- 遇到问题时，必须按第一性原理找到根因并直接修复，禁止用临时方案凑合交差。

## 4. 文档与代码一致性

- 代码实现必须与 `docs/需求设计`、`docs/技术设计`、`docs/UI设计` 对齐。
- 设计或流程不一致时，先更新文档或补充评审结论，再改代码。
- 技术文档与需求文档必须可追溯、可验收、可执行。
- 完成任务时必须检查文档与代码是否同步；若不同步，需列出差异并询问处理方案。
- 紧急修复例外：若问题属于线上阻塞或安全风险，可先按最小风险方案落地，再在同任务内补齐差异记录与处理建议。

## 5. 质量门禁

- 未经用户明确豁免，不跳过依赖安装与模块自检。
- Java 代码任务禁止执行 LSP 诊断（`lsp_*`），原因是 LSP 一直超时且暂时无法解决。
- 按改动模块执行验证：
  - `web`：`pnpm turbo run lint --filter=web`、`pnpm turbo run test --filter=web`、`pnpm turbo run build --filter=web`
  - `server`：`cd apps/server && ./gradlew test`
  - `site`：`cd apps/site && pnpm build`（当前模块未定义 `lint` / `test`，不得擅自补跑不存在的命令）
  - `static-demo`：`pnpm turbo run lint --filter=static-demo`、`pnpm turbo run test --filter=static-demo`、`pnpm turbo run build --filter=static-demo`
  - `packages/*`：对受影响包执行 `pnpm turbo run lint --filter=<pkg>`、`pnpm turbo run test --filter=<pkg>`、`pnpm turbo run build --filter=<pkg>`（若包未定义某任务，需在评审结论中注明原因与替代检查）。
- 所有命令必须 0 退出；失败先修复再继续。

## 5.1 评估后处置规则（执行任务流程）

- 在执行任务流程中进行代码评估时：
  - 对 `需要修复` 的问题必须在当前任务内及时修复并重新验证。
  - 对 `暂不需要修复` 的问题，必须追加记录到对应技术文档（`docs/技术设计/*`）的风险/遗留区域，便于后续追踪与处理。
- 文档记录至少包含：问题描述、影响范围、暂缓理由、建议处理时机。

## 6. 后端基线（常驻）

详细规范见 `apps/server/AGENTS.md`，以下为全局级摘要：

- 阻塞 I/O Controller 必须使用 `@ExecuteOn(TaskExecutors.BLOCKING)` 或 `@Blocking`。
- 禁止手动 `Executors` 与 `CompletableFuture.runAsync` 默认线程池。
- 定时任务统一 `@Scheduled`。
- 安全默认启用 Micronaut Security；CORS 必须白名单。
- 敏感字段（如 openid/remark/body）必须脱敏或降级到 debug。

## 7. skill 触发规则

以下场景必须加载对应 skill 执行：

- skill 之间禁止互相耦合（不得要求“先执行另一个 skill”）。
- 当对应 skill 缺失、不可用或加载失败时，必须停止相关任务执行；并在结论中记录阻塞原因、影响范围与恢复条件。

- 文档创建/更新：`.skills/docs-feature-flow/SKILL.md`
- 前端页面按设计稿落地：`.skills/web-ui-delivery/SKILL.md`
- 后端代码规范（常驻）：`apps/server/AGENTS.md`
- 模块自检流水线：`.skills/module-self-check/SKILL.md`
- server 配置与环境变量：`.skills/server-config/SKILL.md`
- 运维/远端/日志/数据库排障：`.skills/ops-troubleshoot/SKILL.md`
- 参考项目检索与登记：`.skills/reference-project-research/SKILL.md`
- 按技术文档任务执行：`.skills/tech-doc-task-executor/SKILL.md`
- 共享包交付：`.skills/shared-package-delivery/SKILL.md`
- 创建/切换 worktree 开发环境：`.skills/worktree-bootstrap/SKILL.md`
- 环境初始化与依赖检查：`.skills/environment-bootstrap/SKILL.md`
- Git 分支与提交规范：`.skills/git-governance/SKILL.md`
- 包管理与新增依赖：`.skills/package-management/SKILL.md`
- 常见开发任务脚手架：`.skills/common-dev-tasks/SKILL.md`
- API 契约与地址规范：`.skills/api-contract-governance/SKILL.md`
- 代码评审与 100 分量化：`.skills/review-scoring/SKILL.md`
- 低确定性任务的多方案决策：`.skills/options-first-planning/SKILL.md`

## 8. 快速入口

- 环境问题、VPS、Docker、数据库登录、日志查看：`.skills/ops-troubleshoot/SKILL.md`
- 参考项目：`.skills/reference-project-research/SKILL.md`
- 技术文档任务执行：`.skills/tech-doc-task-executor/SKILL.md`
- 文档编写：`.skills/docs-feature-flow/SKILL.md`
- Juzi（句子）接口文档：`docs/juzi/README.md`
- 新建 worktree 并软链接配置：`.skills/worktree-bootstrap/SKILL.md`
- 代码评审打分：`.skills/review-scoring/SKILL.md`
- 多方案评估与决策：`.skills/options-first-planning/SKILL.md`
