---
name: worktree-bootstrap
description: 当需要创建新的 worktree 分支并快速复用本地开发配置时使用。该 skill 内置软链接步骤，避免重复配置和环境漂移。
---

## 目标

- 新 worktree 与主开发环境保持一致。
- 所有 worktree 的 AI 协作规则、skills 与 server 本地配置统一由 `worktree/main` 管理，避免多份配置漂移。
- `.manual` 已废弃，不再作为 worktree bootstrap 的软链接目标。

## 必须软链接

以下软链接目标均为 `worktree/main` 下对应文件/目录。

**注意：** 新 worktree 创建后可能自带 `.skills`、`.opencode/skills`、`.qoder/skills` 等空目录，必须**先删除再创建软链接**，否则 `ln -s` 会失败。

```bash
# 软链接（如目标已存在则先删除）
ln -sf /home/hyl/repository/xiaoyi-gen2/worktree/main/AGENTS.md AGENTS.md
ln -sf /home/hyl/repository/xiaoyi-gen2/worktree/main/AGENTS.md CLAUDE.md
ln -sf /home/hyl/repository/xiaoyi-gen2/worktree/main/AGENTS.md GEMINI.md
ln -sf /home/hyl/repository/xiaoyi-gen2/worktree/main/.memory.md .memory.md
ln -sf /home/hyl/repository/xiaoyi-gen2/worktree/main/apps/server/.env apps/server/.env

# .skills：先删除新 worktree 自带的目录，再创建软链接
rm -rf .skills
ln -s /home/hyl/repository/xiaoyi-gen2/worktree/main/.skills .skills

# .opencode/skills：先删除再链接
rm -rf .opencode/skills
ln -s /home/hyl/repository/xiaoyi-gen2/worktree/main/.skills .opencode/skills

# .qoder/skills（Qoder 项目级 skills）：先删除再链接
rm -rf .qoder/skills
ln -s /home/hyl/repository/xiaoyi-gen2/worktree/main/.skills .qoder/skills
```

## 不再使用

- 不再通过 `/home/hyl/repository/xiaoyi-gen2/shared/` 管理 worktree 的 `AGENTS.md`、`CLAUDE.md`、`GEMINI.md`、`.skills`。
- `.manual` 已废弃，不再为新 worktree 创建 `.manual` 软链接。

## 步骤

1. 创建并切换到新 worktree 目录。
2. 依次创建上面的软链接（注意 `.skills`、`.opencode/skills`、`.qoder/skills` 必须先删除已有目录再链接）。
3. 不要再创建 `.manual` 或任何指向 `shared/` 的 bootstrap 软链接。
4. 校验关键链接是否生效（`ls -la .skills .opencode/skills .qoder/skills`）。
5. 执行最小自检（`pnpm -v`、`java -version`、`pnpm install`）。

## 输出

- 软链接检查结果
- 缺失项与修复动作
- 如发现旧 worktree 仍指向 `shared/`，需记录为待迁移项
