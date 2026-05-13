# Server 部署说明

## 对应服务

- 服务名：server
- 代码目录：`apps/server`
- 部署脚本：`deploy/server/scripts/deploy.sh`
- 线上目录：`/opt/xiaoyi/gen2/server/`
- 日志挂载目录：`/opt/xiaoyi/gen2/server/logs/`
- 容器名：`xiaoyifly-gen2-server`

## 发布方式

这是 **Docker 镜像发布**。

脚本会：

1. 构建 fat jar / 发布产物
2. 打包 release bundle
3. 上传到远端 release 目录
4. 在远端构建 Docker 镜像
5. 停掉旧容器
6. 用指定网络启动新容器
7. 做健康检查
8. 失败时尝试回滚到上一镜像

## 标准命令

```bash
./deploy/server/scripts/deploy.sh
```

如需指定 tag：

```bash
./deploy/server/scripts/deploy.sh v20260325000000-abcdef0
```

## 发布前检查

### 必查 1：server 网络与数据库放通

发布前必须先看：

- `deploy/DEPLOYMENT-TOPOLOGY.md`

尤其确认：

1. server 当前应该运行在 `xiaoyi-gen2-net`
2. `picoclaw-gateway-gen2` 也在 `xiaoyi-gen2-net`
3. PostgreSQL `pg_hba.conf` 已允许 `172.20.0.0/16`

### 必查 2：健康接口目标

默认健康检查：

```text
http://127.0.0.1:29000/health
```

### 必查 3：运行配置

远端环境变量文件：

```text
/opt/xiaoyi/gen2/server/.env
```

发布前至少确认：

- `JDBC_URL`
- `DB_USERNAME`
- `DB_PASSWORD`
- `JUZI_PICOCLAW_BASE_URL`
- `SERVER_LOG_DIR=/app/logs`

## 发布后验证

至少验证：

1. 健康检查成功
2. 登录接口成功
3. 容器在正确网络上
4. PicoClaw 连接正常
5. 宿主机日志目录已挂载且可写

示例命令：

```bash
ssh xiaoyi "curl -sS http://127.0.0.1:29000/health"
ssh xiaoyi "sudo docker inspect xiaoyifly-gen2-server --format '{{.HostConfig.NetworkMode}}'"
ssh xiaoyi "sudo docker logs --tail 200 xiaoyifly-gen2-server 2>&1 | grep -i 'picoclaw\|pico\|gateway\|juzi'"
ssh xiaoyi "sudo docker inspect xiaoyifly-gen2-server --format '{{range .Mounts}}{{.Source}} -> {{.Destination}}{{println}}{{end}}'"
ssh xiaoyi "ls -l /opt/xiaoyi/gen2/server/logs"
```

## 常见故障

### 1. nginx 502

通常说明 server 没起来或健康检查没通过。

优先检查：

- 容器是否 restart loop
- 数据库是否可连
- `pg_hba.conf` 是否允许当前 Docker 子网

### 2. 报 `no pg_hba.conf entry`

说明 server 容器来源网段未被 PostgreSQL 允许。

不要继续反复发版，先修：

- PostgreSQL `pg_hba.conf`
- 对应 Docker 网络子网放通

### 3. PicoClaw 连不上

优先检查：

- server 是否在 `xiaoyi-gen2-net`
- `picoclaw-gateway-gen2` 是否在 `xiaoyi-gen2-net`
- 容器内能否解析 `picoclaw-gateway-gen2`

## 回滚思路

server 发布失败时，优先确保服务恢复可用。

可回滚对象：

- 上一镜像
- 上一可用容器网络方式

不要在服务处于 502 状态时继续做额外结构性改动。
