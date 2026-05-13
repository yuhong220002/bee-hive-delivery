---
name: ops-troubleshoot
description: 当任务涉及开发环境、VPS、Docker、数据库连接、密码登录或日志排障时使用。该 skill 提供运维边界与执行规范，默认只读优先。
---

## 适用环境

- Prod：`ssh xiaoyi`，服务工作目录 `/opt/xiaoyi/fujian/server/run_wework`
- Dev：`ssh yuba`

## 约束

- 默认只读操作
- 写操作、重启、配置修改、DDL/DML 必须先获用户明确授权
- 敏感信息必须脱敏
- 访问线上数据库时，必须先 `ssh xiaoyi` 登录到线上主机，再使用 `127.0.0.1` 作为数据库主机发起连接；禁止在本地直接连线上数据库外网地址。

## 关键路径

- Prod 根目录：`/opt/xiaoyi/fujian/`
- Prod 服务运行目录：`/opt/xiaoyi/fujian/server/run_wework/`
- Prod 配置：`/opt/xiaoyi/fujian/application-prod.yml`
- Prod 运行配置：`/opt/xiaoyi/fujian/server/run_wework/application-prod.yml`
- Prod 日志目录：`/opt/xiaoyi/fujian/server/run_wework/logs/`
- static-demo 目录：`/opt/xiaoyi/fujian/static-demo/`
- Dev 配置：优先 `apps/server/.env`，补充参考 `apps/server/src/main/resources/application.yml`（若存在 `application-dev.yml` 再一并检查）

## Prod 基准容器清单（巡检时用于对照）

- `xiaoyifly-server`
- `xiaoyifly-ai-agent`
- `xiaoyi_elasticsearch`

## 步骤

1. 确认目标环境（dev/prod）与允许操作范围。
2. 先查配置和日志，再查容器和进程状态。
3. 执行最小化命令收集状态、日志和证据。
4. 返回关键输出或摘要，禁止“已执行无结果”。

## 常用命令

- 日志查看：`tail -n 200 logs/application.log`
- 容器状态：`docker ps --format '{{.Names}}\t{{.Status}}'`
- 线上数据库连接：`ssh xiaoyi` 后使用 `psql -h 127.0.0.1 ...`
- Dev 数据库配置检查（优先）：`grep -E "^(DB_|DATASOURCE_|POSTGRES_)" apps/server/.env`
- Dev 数据库配置检查（补充）：`grep -A8 "datasources:" apps/server/src/main/resources/application.yml`

## static-demo 发布规则

- 发布目录为 `/opt/xiaoyi/fujian/static-demo/<timestamp>/`
- `current` 必须是软链接并指向最新版本目录
- 发布顺序：本地构建 -> 打包 zip -> 传输 -> 远端解压到 `<timestamp>` -> 更新 `current`

## static-demo 回滚

- 回滚方式：将 `current` 软链指回上一版本目录
- 回滚验证：确认页面可访问、静态资源 200 响应

## 写操作授权模板

- 目标环境：
- 具体操作（重启/配置修改/DDL/DML/回滚等）：
- 影响范围：
- 预期影响时长：
- 回滚方案：

## 输出

- 执行命令与关键结果
- 风险判断与后续建议
- 若需写操作，列出待授权动作
