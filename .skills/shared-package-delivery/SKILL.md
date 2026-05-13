---
name: shared-package-delivery
description: 当任务修改 packages/types 或 packages/shared 时使用。该 skill 负责导出完整性检查、包构建验证和依赖方影响确认。
---

## 步骤

1. 新增工具前先确认 `@xiaoyi/shared` 是否已有可复用实现。
2. 检查是否新增导出并同步更新入口文件。
3. `types` 变更执行 `pnpm turbo run build --filter=@xiaoyi/types`。
4. `shared` 变更执行 `pnpm turbo run build --filter=@xiaoyi/shared`。
5. 若影响 `web` 或 `server`，补充依赖方编译验证。
6. 识别 breaking change（API 删除/重命名/语义变更），标注影响范围与迁移步骤。
7. 如具备依赖图工具，执行一次循环依赖检查并记录结果。

## 依赖方验证矩阵

- `packages/types` -> `apps/web`、`apps/server`
- `packages/shared` -> `apps/web`、`apps/server`

## 输出

- 导出变更列表与影响模块
- breaking change 列表与迁移说明
- 构建命令与结果
