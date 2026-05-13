---
name: git-governance
description: 当任务涉及分支命名、提交规范或提交前检查时使用。该 skill 提供仓库统一 Git 规则与 Conventional Commits 格式。
---

## 分支规则

- 主分支：`main`
- 推荐多分支并行：`git worktree`
- 分支命名：
  - `feature/<module>-<description>`
  - `bugfix/<module>-<description>`
  - `hotfix/<description>`
  - `refactor/<description>`

## 提交规则

- 标题格式：`<type>(<scope>): <summary>`
- 破坏性变更：使用 `!`，例如 `feat(server)!: ...`
- `type`：`feat`、`fix`、`refactor`、`perf`、`test`、`docs`、`chore`
- `scope`：`web`、`server`、`shared`、`docs`、`infra`（需要时可用 `server.scheduler` 这类二级 scope）
- 单次提交只写一个 `scope`；跨模块改动请拆分提交
- `summary`：中文、结果导向，避免“实现一下/优化代码”这类空泛描述

## 提交正文

- `feat`、`fix`、`refactor`、`perf` 必填正文，建议用下面模板：

```text
Why:
- 说明变更背景/问题

What:
- 变更点 1
- 变更点 2

Impact:
- 影响范围、兼容性、风险
```

- `test`、`docs`、`chore` 正文可选

## 页脚规则

- 关联任务：`Refs: #123` 或 `Closes: #123`
- 破坏性变更必须追加：`BREAKING CHANGE: <迁移说明>`

## 提交粒度

- 一个提交只表达一个意图
- 功能代码与对应测试应在同一提交
- 禁止 `WIP`、`临时改` 等不可审计标题

## 提交前要求

1. 执行对应模块自检并确保 0 退出码。
2. 汇总改动范围与风险。
3. 非技术文档任务执行模式下，提交前必须得到用户确认。

## 输出

- 分支名与提交信息建议
- 提交前检查清单结果
