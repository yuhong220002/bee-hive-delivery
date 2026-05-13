# AMK Dashboard 部署说明

## 对应服务

- 服务名：amk-dashboard
- 代码目录：`apps/amk-dashboard`
- 部署脚本：`deploy/amk-dashboard/scripts/deploy.sh`
- 线上目录：`/opt/xiaoyi/gen2/web/`（与 web 共用，发布会互相覆盖）

## 发布方式

这是 **静态站点发布**（Vite 构建）。

脚本会：

1. 安装依赖
2. 清空 `apps/amk-dashboard/dist`
3. 执行 `pnpm build`
4. 检查 `dist/index.html` 是否存在
5. 打包 `dist/`
6. 上传到远端 timestamp 目录
7. 切换 `current` 软链

## 标准命令

```bash
./deploy/amk-dashboard/scripts/deploy.sh
```

## 发布前检查

1. `apps/amk-dashboard/vite.config.ts` 构建配置正常。
2. `apps/amk-dashboard/dist/` 会由本次构建重新生成，不要依赖旧产物。

## 发布后验证

至少验证：

1. 远端 `current` 是否指向新目录
2. `dist/index.html` 是否存在
3. 页面是否可直接访问

示例检查：

```bash
ssh xiaoyi "readlink -f /opt/xiaoyi/gen2/web/current"
ssh xiaoyi "ls /opt/xiaoyi/gen2/web/current/index.html"
```

## 常见故障

### 1. 发布后页面没变化

优先检查：

- 是否真的生成了新的 `dist/`
- `deploy.sh` 是否上传了旧产物
- `current` 软链是否已经切换

### 2. 与 web 发布互相覆盖

amk-dashboard 和 web 部署到远端同一目录 `/opt/xiaoyi/gen2/web/`，后者发布会覆盖前者。这是预期行为，但如果误操作可以先确认当前需要哪个服务在线。

## 回滚思路

amk-dashboard 发布本质是静态目录切换，优先做法是：

- 将 `current` 软链切回上一版本目录
