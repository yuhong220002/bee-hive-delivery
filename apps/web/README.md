# 小翊AI 后台管理 (web)

## 本地开发

```bash
cd apps/web
pnpm install
pnpm dev
```

访问 http://localhost:5173（或其他 Vite 分配的端口）

### 环境变量

| 变量 | 说明 | 默认值 |
|------|------|--------|
| `VITE_API_BASE_URL` | API 服务器地址 | `http://localhost:29000`（本地 mock server） |

本地调试时，创建 `.env.local` 配置文件：

```bash
echo "VITE_API_BASE_URL=http://localhost:29000" > .env.local
```

> **注意**：`.env.local` 不会提交到 git。

## 生产构建

```bash
pnpm build
```

产物输出到 `dist/`，可部署到任意静态托管服务（Vercel、Cloudflare Pages、Nginx 等）。

### Nginx 配置参考

```nginx
upstream mock_server {
    server 127.0.0.1:29000;
    keepalive 64;
}

server {
    listen 80;
    server_name your-domain.com;
    root /path/to/web/dist;
    index index.html;

    # CORS preflight
    if ($request_method = OPTIONS) {
        add_header Access-Control-Allow-Origin '$http_origin';
        add_header Access-Control-Allow-Methods 'GET, POST, PUT, DELETE, PATCH, OPTIONS';
        add_header Access-Control-Allow-Headers 'Content-Type, Authorization, X-Tenant-Id, X-Real-IP';
        add_header Access-Control-Max-Age 86400;
        add_header Content-Length 0;
        add_header Content-Type text/plain;
        return 204;
    }
    add_header Access-Control-Allow-Origin '$http_origin' always;
    add_header Access-Control-Allow-Methods 'GET, POST, PUT, DELETE, PATCH, OPTIONS' always;

    # API 反向代理
    location /api/ {
        proxy_pass http://mock_server;
        proxy_http_version 1.1;
        proxy_set_header Host            $host;
        proxy_set_header X-Real-IP       $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
    }

    # SPA 路由 fallback
    location / {
        try_files $uri $uri/ /index.html;
    }
}
```

> **重要**：`/api/` 路径必须反代到 mock-server（端口 29000），否则生产环境 API 请求会 404。
> 如果 mock-server 部署在独立域名（如 `api.xiaoyi.aoboz.site`），将 `proxy_pass` 改为对应地址。

## 目录结构

```
apps/web/src/
├── App.tsx              # 根组件
├── main.tsx             # 入口
├── routes/
│   └── AppRoutes.tsx     # 路由配置（含登录、后台各模块路由）
└── views/
    ├── LoginPage.tsx
    ├── OverviewView.tsx
    └── modules/          # 各功能模块视图
        ├── AnalyticsView.tsx
        ├── UserManagementView.tsx
        ├── TagManagementView.tsx
        └── ...
```
