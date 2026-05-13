---
name: web-ui-delivery
description: 当用户要求开发或改造 apps/web 页面、组件和交互时使用。该 skill 负责按 UI 设计文档落地实现并完成构建与测试验证。
---

## 必读

- `docs/UI设计/<应用目录>/交互框架.md`
- `docs/UI设计/<应用目录>/视觉规范.md`
- `docs/UI设计/<应用目录>/mockups/*`
- 默认应用目录：`static-demo`（如任务未明确其他目录）

## 文档一致性规则

- 实现必须与设计稿一一对应，组件样式与交互状态不得偏离。
- 若设计与需求/技术流程冲突，先补齐文档差异再改代码。
- 页面需覆盖加载、空态、成功、失败等关键状态。
- Mock 文档名为中文、实现目录为英文时，必须在文档或 PR 说明标注映射关系。
- TypeScript 保持严格模式，优先函数式组件与 Hooks。
- 共享类型从 `@xiaoyi/types` 引入，共享工具从 `@xiaoyi/shared` 引入。
- API 调用使用 `fetch` 或 HTTP 客户端，数据状态优先 React Query/SWR 管理。
- 样式使用 Tailwind 实用类，保持类型安全和可维护性。

## 步骤

1. 建立 Mock 文档与实现目录映射关系。
2. 先检查 UI 文档路径是否存在；不存在时先补齐文档或与用户确认目标目录。
3. 按视觉规范 token 与组件规则实现页面。
4. 覆盖关键状态：加载、空态、错误、成功。
5. 若设计与实现冲突，先按顺序同步：视觉规范 -> 页面 Mock -> 页面代码。
6. 执行 `pnpm turbo run build --filter=web`。
7. 执行 `pnpm turbo run test --filter=web`。

## 输出

- 页面映射表（Mock -> 代码目录）
- UI 差异项与处理结论
