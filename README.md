# Xiaoyi Monorepo (Turborepo + pnpm)

使用 Turborepo + pnpm workspaces 管理的 monorepo。

## 项目结构

```
.
├── apps/
│   ├── web/              # Vite 仪表盘前端应用
│   └── server/           # Micronaut Java 后端服务
├── packages/             # 共享包（待添加）
├── turbo.json            # Turborepo 配置
├── pnpm-workspace.yaml   # pnpm workspace 配置
└── package.json          # 根目录配置
```

## 技术栈

| 应用 | 技术 | 包管理器 |
|------|------|---------|
| web | Vite 6 + React 18 + React Router 7 | pnpm |
| server | Java 21 + Micronaut 4.10.6 | Gradle 9.2.1 |

## 快速开始

### 1. 安装依赖

```bash
pnpm install
```

### 2. 运行开发服务器

```bash
pnpm dev
```

### 3. 构建应用

```bash
pnpm build
```

### 4. 运行测试

```bash
pnpm test
```

### 5. 运行 Lint

```bash
pnpm lint
```

### 6. 清理构建产物

```bash
pnpm clean
```

## 单独运行应用

### Vite Web App

```bash
# 进入 web 应用目录
cd apps/web

# 开发模式
pnpm dev

# 构建
pnpm build

# 本地预览构建产物
pnpm preview
```

### Java Server

```bash
# 进入 server 应用目录
cd apps/server

# 首次运行需要初始化 Gradle Wrapper
gradle wrapper --gradle-version 9.2.1

# 开发模式
./gradlew run

# 构建
./gradlew build

# 运行测试
./gradlew test

# 清理
./gradlew clean
```

## Turborepo 命令

```bash
# 只构建 web 应用
pnpm turbo run build --filter=web

# 只构建 server 应用
pnpm turbo run build --filter=@xiaoyi/server

# 构建所有应用
pnpm turbo run build

# 查看哪些任务会被执行（不实际执行）
pnpm turbo run build --dry-run

# 强制重新构建，忽略缓存
pnpm turbo run build --force
```

## 缓存

Turborepo 自动缓存构建结果，避免重复执行相同的任务。

- **本地缓存**：自动缓存构建产物
- **远程缓存**：可配置 Nx Cloud 或自建缓存服务器
- **增量构建**：只重新构建修改过的项目

## 添加新应用

### React 应用

```bash
cd apps
pnpm create vite@latest myapp -- --template react-ts
```

### Vite 应用

```bash
cd apps
pnpm create vite@latest myapp -- --template react-ts
```

## 共享包（Packages）

在 `packages/` 目录下创建共享代码：

```bash
mkdir packages/shared
cd packages/shared
pnpm init
```

然后在其他应用的 `package.json` 中引用：

```json
{
  "dependencies": {
    "@xiaoyi/shared": "workspace:*"
  }
}
```

## 环境变量

创建 `.env.local` 文件：

```bash
# Web 应用
NEXT_PUBLIC_API_URL=http://localhost:3000
```

## 配置文件

- `turbo.json` - Turborepo 任务配置
- `pnpm-workspace.yaml` - pnpm workspace 配置
- `.gitignore` - Git 忽略规则

## 性能优化

Turborepo 的缓存机制可以显著加快构建速度：

1. **本地缓存**：自动缓存构建产物
2. **远程缓存**：可配置 Nx Cloud 或自建缓存服务器
3. **增量构建**：只重新构建修改过的项目

## 故障排除

### pnpm workspace 问题

```bash
# 清理 node_modules
find . -name "node_modules" -type d -prune -exec rm -rf '{}' +

# 重新安装
pnpm install
```

### 构建问题

```bash
# 清理 Turbo 缓存
rm -rf .turbo

# 重新构建
pnpm build
```

## CI/CD 示例

GitHub Actions 示例：

```yaml
name: Build

on: [push, pull_request]

jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: pnpm/action-setup@v2
        with:
          version: 9
      - uses: actions/setup-node@v4
        with:
          node-version: '18'
          cache: 'pnpm'
      - run: pnpm install
      - run: pnpm build
      - run: pnpm test
```

## 许可证

MIT
