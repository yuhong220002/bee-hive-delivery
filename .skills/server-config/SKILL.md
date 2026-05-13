---
name: server-config
description: 当任务涉及 apps/server 配置、数据库连接或环境变量约束时使用。该 skill 负责配置源一致性、示例同步和测试验证。
---

## 必读

- `apps/server/src/main/resources/application.yml`
- `apps/server/.env.example`
- `apps/server/.env`

## 规则

- `application.yml` 作为模板，不写真实密钥/凭证。
- 数据库真实连接信息不得硬编码到 `application.yml`。
- 本地敏感信息优先走环境变量，必要时在 `.env` 兜底。
- 新增或调整配置项必须同步更新 `apps/server/.env.example`。
- 若存在 `application-dev.yml`，可作为 dev profile 的补充配置；不存在时不得阻塞流程。

## 步骤

1. 识别配置来源（环境变量、`.env`、可选 dev 配置、模板默认值）。
2. 配置改动同步更新 `apps/server/.env.example`。
3. 执行 `cd apps/server && ./gradlew test`。

## 输出

- 配置变更清单（键名、来源、默认值策略）
- 敏感信息与脱敏处理说明
