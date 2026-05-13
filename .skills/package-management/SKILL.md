---
name: package-management
description: 当任务涉及新增依赖、修改包构建或共享包导出时使用。该 skill 统一前端、后端和共享包的依赖管理动作。
---

## 前端依赖

- 在 `apps/web` 下执行：`pnpm add <package-name>`

## 后端依赖

- 在 `apps/server/build.gradle` 的 `dependencies` 中新增条目

## 共享包导出

- `packages/types` 或 `packages/shared` 新增导出后，必须更新对应入口文件
- 构建校验：
  - `pnpm turbo run build --filter=@xiaoyi/types`
  - `pnpm turbo run build --filter=@xiaoyi/shared`

## 输出

- 依赖变更清单
- 构建验证结果
