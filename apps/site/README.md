# 小翊AI 官网 (site)

## 本地开发

```bash
cd apps/site
pnpm install
pnpm dev
```

访问 http://localhost:5173

### 环境变量

| 变量 | 说明 | 默认值 |
|------|------|--------|
| `VITE_API_BASE_URL` | API 服务器地址 | `http://localhost:29000`（本地 mock server） |
| `VITE_DASHBOARD_URL` | 跳转后台地址 | `https://f2.xiaoyifly.com` |

本地调试时，复制 `.env`（已配置好指向 mock server）即可，无需手动创建。

```bash
cp .env .env.local
```

> **注意**：`.env` 和 `.env.local` 均已在 `.gitignore` 中，不会提交到 git。

## 生产构建

```bash
pnpm build
```

产物输出到 `dist/`，可部署到任意静态托管服务（Vercel、Cloudflare Pages、Nginx 等）。

### Nginx 配置参考

```nginx
server {
    listen 80;
    server_name your-domain.com;
    root /path/to/site/dist;
    index index.html;

    location / {
        try_files $uri $uri/ /index.html;
    }
}
```

## 目录结构

```
apps/site/src/
├── App.tsx              # 根组件 + 路由配置
├── main.tsx             # 入口
├── pages/               # 页面组件
│   ├── Home.tsx
│   ├── Trial.tsx        # 试用注册页
│   ├── UserAgreementPage.tsx
│   └── PrivacyPolicyPage.tsx
└── components/          # 公共组件
```
