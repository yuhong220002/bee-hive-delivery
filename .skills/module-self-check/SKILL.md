---
name: module-self-check
description: 当代码改动进入交付前验证阶段时使用。该 skill 负责按模块执行标准 lint/test/build 或 gradle test，确保命令全部 0 退出。
---

## 标准

- 所有命令必须 0 退出码。
- `web` 的 lint 基线为 0 warning / 0 error。
- 未经用户明确允许，不得跳过自检。

## 步骤

1. 根目录执行 `pnpm install`（用户明确跳过除外）。
2. 按改动模块执行：
   - `web`: `pnpm turbo run lint --filter=web`、`pnpm turbo run test --filter=web`、`pnpm turbo run build --filter=web`
   - `server`: `cd apps/server && ./gradlew test`
   - `types`: `pnpm turbo run build --filter=@xiaoyi/types`
   - `shared`: `pnpm turbo run build --filter=@xiaoyi/shared`
3. 多模块改动可执行统一入口：`pnpm turbo run lint`、`pnpm turbo run test`、`pnpm turbo run build`。
4. 命令失败先修复再重跑，直到全部通过。

## 输出

- 执行命令与结果摘要
- 未执行项与原因（如存在）
