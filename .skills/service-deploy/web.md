# Web 部署说明

## 对应服务

- 服务名：web
- 代码目录：`apps/web`
- 部署脚本：`deploy/web/scripts/deploy.sh`
- 线上目录：`/opt/xiaoyi/gen2/web/`

## 发布方式

这是 **静态站点发布**。

默认优先顺序：

1. **本地 GitHub CLI 触发 GitHub Actions**（首选）
2. GitHub 页面手工触发 `.github/workflows/deploy-web.yml`
3. 本地脚本 `deploy/web/scripts/deploy.sh`（仅兜底）

脚本会：

1. 安装依赖
2. 清空 `apps/web/out`
3. 执行 `pnpm build`
4. 检查关键入口文件是否存在
5. 打包 `out/`
6. 上传到远端 timestamp 目录
7. 切换 `current` 软链

## 标准命令

### 首选：本地 GitHub CLI 触发 GitHub Actions

```bash
gh workflow run deploy-web.yml
gh run list --workflow deploy-web.yml --limit 1
gh run watch <run-id>
gh run view <run-id>
```

必要时可先查看最近的 web 发布：

```bash
gh run list --workflow deploy-web.yml --limit 5
gh run view <run-id>
```

### 备选：GitHub 页面手工触发

- 工作流：`.github/workflows/deploy-web.yml`

### 兜底：本地脚本直连服务器

```bash
./deploy/web/scripts/deploy.sh
```

## 发布前检查

1. `apps/web/vite.config.ts` 的构建输出仍指向 `out/`。
2. `apps/web/out/` 会由本次构建重新生成，不要依赖旧产物。
3. 确认构建后至少存在 `out/index.html`。
4. 若走 GitHub Actions，先确认本机 `gh auth status` 正常，且 workflow `deploy-web.yml` 存在。
5. 若走 GitHub Actions，必须确认本次发布使用的分支 / ref 正确，不要默认认为当前默认分支就是目标版本。
6. 若走 GitHub Actions，必须确认仓库 secrets 已配置：`SERVER_SSH_KEY`、`SERVER_HOST`、`SERVER_PORT`、`SERVER_USER`。

## 发布后验证

至少验证：

1. 远端 `current` 是否指向新目录
2. 新页面静态文件是否存在
3. 页面是否可直接访问
4. 若走 GitHub Actions，确认对应 run 已成功结束，而不是只看 workflow 已触发
5. 明确区分“GitHub workflow run 成功”和“线上页面已验证通过”；前者不等于后者

示例检查：

```bash
ssh xiaoyi "readlink -f /opt/xiaoyi/gen2/web/current"
ssh xiaoyi "find /opt/xiaoyi/gen2/web/current -maxdepth 2 -name index.html | sort"
```

## 常见故障

### 1. 发布后页面没变化

优先检查：

- GitHub Actions run 是否实际执行到了 `Deploy web` 步骤
- 是否真的生成了新的 `out/`
- `deploy.sh` 是否上传了旧产物
- `current` 软链是否已经切换

### 2. 页面文件存在，但页面看起来没有变化

优先检查：

- 当前入口页是否仍是旧缓存内容
- 构建产物中的 `assets/` 是否与最新时间戳目录一致
- 远端 `current` 软链是否已切换到本次发布目录

### 3. web 发布后 AMK Dashboard 也变化了

优先检查：

- `web` 与 `amk-dashboard` 共用 `/opt/xiaoyi/gen2/web/` 目录，这种覆盖是预期行为
- 本次发布目标是否本来应该是 `amk-dashboard`

## 回滚思路

web 发布本质是静态目录切换，优先做法是：

- 将 `current` 软链切回上一版本目录
