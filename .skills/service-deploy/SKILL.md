---
name: service-deploy
description: 当任务涉及发布或部署服务到线上环境时使用。该 skill 收敛 deploy/ 目录下的部署脚本与前后置检查流程。
---

## 适用场景

当用户说下面这些话时使用：

- “发布 web”
- “发布 amk-dashboard”
- “发布 dashboard”
- “部署 server”
- “发布 site”
- “重新部署站点”
- “把 web/server/site/amk-dashboard 发到线上”

## 目标

把仓库里已经存在的部署脚本和运行约束统一收敛到一个 skill 入口，避免每次都重新去 `deploy/` 目录手工摸索。

## 服务映射

### 1. web

- 对应目录：`deploy/web/`
- 说明文档：`web.md`
- 典型请求：
  - 发布 web
  - 部署后台前端
  - 发布 admin 页面

### 2. amk-dashboard

- 对应目录：`deploy/amk-dashboard/`
- 说明文档：`amk-dashboard.md`
- 典型请求：
  - 发布 amk
  - 发布 amk-dashboard
  - 发布 dashboard
  - 部署 AMK Dashboard

### 3. server

- 对应目录：`deploy/server/`
- 说明文档：`server.md`
- 典型请求：
  - 发布 server
  - 部署后端
  - 重启/发布 API 服务

### 4. site

- 对应目录：`deploy/site/`
- 说明文档：`site.md`
- 典型请求：
  - 发布 site
  - 发布官网
  - 部署 official site

## 使用规则

1. 先判断用户说的是 `web`、`amk-dashboard`/`amk`、`server` 还是 `site`。
2. 再进入对应的 `web.md` / `amk-dashboard.md` / `server.md` / `site.md`。
3. `web` 与 `site` 发布默认按以下顺序执行：先用本地 GitHub CLI（`gh`）触发 GitHub Actions；其次用 GitHub 页面手工触发 workflow；只有前两者都不可用，或用户明确要求走本地脚本时，才回退到 `deploy/web/scripts/deploy.sh` 或 `deploy/site/scripts/deploy.sh`。
4. 不要先手工 SSH 到服务器发版，除非 GitHub 发布链路不可用或用户明确要求。
5. 如果本机可用 GitHub CLI（`gh`），优先在本地用 `gh workflow run`、`gh run list`、`gh run watch`、`gh run view` 触发并跟踪发布。
6. 不要混用不同服务的发布脚本或工作流。
7. 发布前必须做服务对应的前置检查。
8. 发布后必须做服务对应的验证。
9. 如果涉及 server 网络、数据库、PicoClaw，必须额外参照：
   - `deploy/DEPLOYMENT-TOPOLOGY.md`

## 总体约束

- `web`、`amk-dashboard` 和 `site` 是静态文件发布，不要误用 server 脚本。
- `amk-dashboard` 与 `web` 部署到远端同一目录（`/opt/xiaoyi/gen2/web/`），发布会互相覆盖，这是预期行为。
- `server` 是 Docker 镜像发布，不要误以为只是上传 jar。
- `web` 默认对应 GitHub workflow：`.github/workflows/deploy-web.yml`。
- `site` 默认对应 GitHub workflow：`.github/workflows/deploy-site.yml`。
- 如果用户只说"发布"，但没有明确服务名，必须先确认是：
  - web
  - amk-dashboard
  - server
  - site
- 如果发布失败，先保服务可用，再继续修问题。

## 输出要求

执行部署时，至少输出：

1. 使用的脚本路径
2. 发布前检查结果
3. 发布产物/版本标识
4. 发布后验证结果
5. 若失败，说明回滚状态或当前服务状态
