---
name: api-contract-governance
description: 当任务涉及接口基础地址、健康检查、租户请求头、前端 API 地址配置或 AI agent 预留接口时使用。该 skill 统一 API 契约基线。
---

## 业务后端接口

- 基础地址：`http://localhost:12900`
- 健康检查：`GET /health`
- 指标监控：`GET /metrics`
- 环境信息：`GET /env`
- 租户规则：所有 API 从 `X-Tenant-Id` Header 获取租户 ID
- API 文档：Micronaut OpenAPI（需按项目配置启用）

## AI Agent 接口（预留）

- 基础地址：`http://localhost:9000`
- 健康检查：`GET /health`
- 服务定位：作为基础 AI 能力服务，被业务 API 调用，不反向调用业务 API

## 前端 API 集成

- `apps/web` 当前为 Vite 前端应用，不再依赖 `refine-provider.tsx` 或 Next.js 转发。
- 前端默认 API 地址应通过应用内配置或环境变量显式注入，禁止继续引用已删除的旧路径。
- 若为 Vite 应用，优先使用 `VITE_*` 环境变量约定管理 API 地址。
- 若后续启用共享常量包，再将 API 地址常量上收至 `packages/shared`。

## 输出

- 契约变更清单
- Header 与地址兼容性检查结果
