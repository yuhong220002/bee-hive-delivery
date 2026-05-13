---
name: common-dev-tasks
description: 当任务属于仓库高频脚手架操作（新增页面、新增 API、新增 AI 接口、新增共享类型）时使用。该 skill 提供最小可交付步骤。
---

## 新增前端页面

1. 先确认目标前端应用的路由模式，不得默认假设为 Next.js App Router。
2. 对 `apps/web`：在 `apps/web/src/views/` 新增页面组件，并在 `apps/web/src/routes/AppRoutes.tsx` 注册路由。
3. 如涉及导航菜单，更新 `apps/web/src/data/navigation.ts`。
4. 若任务目标不是 `apps/web`，按对应应用现有结构新增页面与路由。

## 新增 Java API

1. 在 `apps/server/src/main/java/com/xiaoyi/**/controller/` 创建控制器（按业务模块归档）
2. 使用 `@Controller`，并声明 `@Get/@Post` 等接口
3. Service 层使用 `@Singleton`，通过 IoC 注入依赖

## 新增 AI Agent 接口（预留）

1. 在 `apps/server/src/main/java/com/xiaoyi/**/controller/` 创建控制器（按业务模块归档）
2. 声明 HTTP 接口并在 Service 层接入 AI SDK

## 新增共享类型

1. 先检查 `packages/types` 是否已启用（目录是否存在）
2. 若已启用：修改 `packages/types/src/` 并同步更新 `packages/types/src/index.ts` 导出
3. 若未启用：先与用户确认是否需要初始化共享包，再继续类型交付

## 输出

- 任务类型与执行步骤记录
- 新增文件路径与验证结果
