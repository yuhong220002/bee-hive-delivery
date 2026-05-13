# Dashboard Scaffold

基于 React 18 + TypeScript + Tailwind CSS + Vite 的后台管理脚手架

## 技术栈

- **React** 18.3 - UI框架
- **TypeScript** 5.6 - 类型系统
- **Tailwind CSS** 3.4 - 样式框架
- **Vite** 6.0 - 构建工具
- **React Router** 7.1 - 路由管理
- **Lucide React** - 图标库
- **clsx + tailwind-merge** - 样式工具

## 目录结构

```
src/
├── components/
│   ├── layout/        # 布局组件
│   │   ├── DashboardShell.tsx
│   │   ├── DashboardSidebar.tsx
│   │   └── DashboardHeader.tsx
│   └── widgets/       # 通用组件
│       ├── Tabs.tsx
│       ├── Dialog.tsx
│       ├── ModuleCard.tsx
│       ├── StatCard.tsx
│       ├── StatusBadge.tsx
│       └── EmptyHint.tsx
├── views/
│   ├── modules/       # 业务页面
│   ├── OverviewView.tsx
│   └── ComingSoonPage.tsx
├── routes/
│   └── AppRoutes.tsx  # 路由配置
├── types/
│   └── index.ts       # 类型定义
├── data/
│   └── navigation.ts  # 导航配置
└── lib/
    └── utils.ts       # 工具函数

## 快速开始

```bash
npm install
npm run dev
```

## 组件使用

### Tabs

```tsx
import { Tabs } from '@/components/widgets'

const items = [
  { key: 'tab1', label: '标签1' },
  { key: 'tab2', label: '标签2' },
]

<Tabs items={items} activeKey={activeTab} onChange={(key) => setActiveTab(key)} />
```

### StatCard

```tsx
import StatCard from '@/components/widgets/StatCard'

<StatCard label="总用户数" value="12,680" delta="+12.5%" tone="success" />
```

### ModuleCard

```tsx
import ModuleCard from '@/components/widgets/ModuleCard'

<ModuleCard title="数据统计" description="描述">
  <p>内容</p>
</ModuleCard>
```

### StatusBadge

```tsx
import StatusBadge from '@/components/widgets/StatusBadge'

<StatusBadge status="success">已上线</StatusBadge>
```

### Dialog

```tsx
import Dialog from '@/components/widgets/Dialog'

<Dialog open={isOpen} onClose={() => setIsOpen(false)} title="标题">
  <p>内容</p>
</Dialog>
```

## 添加新页面

1. 在 `src/views/modules/` 创建页面组件
2. 在 `src/routes/AppRoutes.tsx` 添加路由
3. 在 `src/data/navigation.ts` 添加导航配置

## 命名规范

- 组件文件：PascalCase (e.g., `DashboardSidebar.tsx`)
- 工具函数：camelCase (e.g., `formatDate.ts`)
- 样式类：kebab-case (使用 Tailwind)
