---
name: environment-bootstrap
description: 当需要初始化本地开发环境、检查依赖版本或执行首次启动时使用。该 skill 统一 Node、pnpm、JDK 与基础启动命令。
---

## 依赖基线

- Node.js >= 18（建议 nvm）
- pnpm >= 9（项目约定 `pnpm@9.0.0`）
- JDK 21
- PostgreSQL 客户端或本地容器

## 步骤

1. 检查版本：`node -v`、`pnpm -v`、`java -version`。
2. 根目录安装依赖：`pnpm install`。
3. 按模块启动：
   - web：`cd apps/web && pnpm dev`
   - server：`cd apps/server && ./gradlew run`
4. 构建共享包（如需要）：`pnpm turbo run build --filter=@xiaoyi/types`。

## 输出

- 版本检查结果
- 依赖安装与启动结果
