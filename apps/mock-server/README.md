# Mock Server

## 快速启动

```bash
cd apps/mock-server
npm install
npm start
```

端口默认 `29000`，可通过环境变量覆盖：

```bash
PORT=8080 npm start
```

## PM2 部署

```bash
pm2 start ecosystem.config.cjs
pm2 list
pm2 logs mock-server
```

## Nginx 配置

mock-server 默认监听 `29000` 端口，由 nginx 做反向代理对外暴露：

```nginx
upstream mock_server {
    server 127.0.0.1:29000;
    keepalive 64;
}

server {
    listen 80;
    server_name api.xiaoyi.local;  # 按需修改

    # CORS 预检请求在 nginx 层处理，避免跨域 preflight 到达后端
    location /api/ {
        if ($request_method = OPTIONS) {
            add_header Access-Control-Allow-Origin '*';
            add_header Access-Control-Allow-Methods 'GET, POST, PUT, DELETE, PATCH, OPTIONS';
            add_header Access-Control-Allow-Headers 'Content-Type, Authorization, X-Tenant-Id, X-Real-IP';
            add_header Access-Control-Max-Age 86400;
            add_header Content-Length 0;
            add_header Content-Type text/plain;
            return 204;
        }

        proxy_pass http://mock_server;
        proxy_http_version 1.1;
        proxy_set_header Host            $host;
        proxy_set_header X-Real-IP       $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;

        # CORS 响应头由 nginx 统一设置，mock-server 的 origin=* 配合 credentials=false 即可
        add_header Access-Control-Allow-Origin '$http_origin' always;
        add_header Access-Control-Allow-Methods 'GET, POST, PUT, DELETE, PATCH, OPTIONS' always;
        add_header Access-Control-Allow-Headers 'Content-Type, Authorization, X-Tenant-Id, X-Real-IP' always;
    }

    # 可选：独立 health check
    location /health {
        proxy_pass http://mock_server;
    }
}
```

## 接口列表

| 方法 | 路径 | 说明 |
|------|------|------|
| `POST` | `/api/admin/v1/auth/login` | 登录 |
| `POST` | `/api/auth/sms/send` | 发送验证码 |
| `POST` | `/api/auth/sms/verify` | 校验验证码 |
| `POST` | `/api/auth/invite/verify` | 校验邀请码 |
| `POST` | `/api/auth/register` | 注册 |
| `GET` | `/health` | 健康检查 |

## 调试账号

| 账号 | 密码 |
|------|------|
| `admin` | `admin123` |
| `13800138000` | `123456`（需先注册） |

**邀请码**：`XYAI6K`、`TEST01`、`DEBUG2`（任一均可）

**固定验证码**：`8848`（所有接口通用）
