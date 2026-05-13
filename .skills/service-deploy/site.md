# Site 部署说明

## 对应服务

- 服务名：site
- 代码目录：`apps/site`
- 部署脚本：`deploy/site/scripts/deploy.sh`
- 线上目录：`/opt/xiaoyi/gen2/official-site/`

## 发布方式

这是 **官网/站点静态文件发布**。

默认优先顺序：

1. **本地 GitHub CLI 触发 GitHub Actions**（首选）
2. GitHub 页面手工触发 `.github/workflows/deploy-site.yml`
3. 本地脚本 `deploy/site/scripts/deploy.sh`（仅兜底）

脚本会：

1. 安装依赖
2. 执行 `pnpm build`
3. 检查 `dist/` 目录
4. 打包 `dist/`
5. 上传到远端 timestamp 目录
6. 切换 `current` 软链

## 标准命令

### 首选：本地 GitHub CLI 触发 GitHub Actions

```bash
gh workflow run deploy-site.yml
gh run list --workflow deploy-site.yml --limit 1
gh run watch <run-id>
gh run view <run-id>
```

必要时可先查看最近的 site 发布：

```bash
gh run list --workflow deploy-site.yml --limit 5
gh run view <run-id>
```

### 备选：GitHub 页面手工触发

- 工作流：`.github/workflows/deploy-site.yml`

### 兜底：本地脚本直连服务器

```bash
./deploy/site/scripts/deploy.sh
```

## 发布前检查

1. `apps/site/dist` 应由本次构建生成
2. 确认没有把 `site` 和 `web` 搞混
3. 如有 nginx 配置联动，确认：
   - `deploy/site/nginx/official-site.conf`
4. 若走 GitHub Actions，先确认本机 `gh auth status` 正常，且 workflow `deploy-site.yml` 存在。
5. 若走 GitHub Actions，必须确认本次发布使用的分支 / ref 正确，不要默认认为当前默认分支就是目标版本。
6. 若走 GitHub Actions，必须确认仓库 secrets 已配置：`SERVER_SSH_KEY`、`SERVER_HOST`、`SERVER_PORT`、`SERVER_USER`。

## 发布后验证

至少验证：

1. 远端 `current` 软链是否已切换
2. 新静态文件是否已经解压到新版本目录
3. 站点首页是否可访问
4. 若走 GitHub Actions，确认对应 run 已成功结束，而不是只看 workflow 已触发
5. 明确区分“GitHub workflow run 成功”和“线上站点已验证通过”；前者不等于后者

示例检查：

```bash
ssh xiaoyi "readlink -f /opt/xiaoyi/gen2/official-site/current"
```

## 常见故障

### 1. 发布成功但页面没变化

优先检查：

- GitHub Actions run 是否实际执行到了 `Deploy site` 步骤
- `current` 是否真的切换
- 浏览器缓存
- nginx 是否仍指向旧目录

### 2. 构建成功但线上空白

优先检查：

- `dist/` 是否完整
- 解压目录是否正确
- 是否误发到了 `web` 的目录

## 回滚思路

site 与 web 一样，本质上是静态目录切换。

最快回滚方式：

- 把 `current` 软链切回上一版本目录
