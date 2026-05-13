# Dashboard UI 规范

## 目录

1. [组件规范](#组件规范)
2. [布局规范](#布局规范)
3. [样式规范](#样式规范)

---

## 组件规范

### Tabs (标签页导航)

用于页面内的 Tab 切换，如设置页、功能分区等。

**使用方式：**

```tsx
import Tabs, { type TabItem } from '@/components/widgets/Tabs'

const TABS: TabItem[] = [
  { key: 'overview', label: '总览' },
  { key: 'settings', label: '设置' },
  { key: 'advanced', label: '高级', icon: <Shield className="h-4 w-4" /> },
]

const [activeTab, setActiveTab] = useState('overview')

<Tabs items={TABS} activeKey={activeTab} onChange={setActiveTab} />
```

**设计规范：**

| 属性 | 规范 |
|------|------|
| 容器 | `border-b border-border/70` 底部分隔线 |
| 布局 | `flex gap-1` 而非 grid，每个 Tab 宽度自适应内容 |
| Tab 项 | `whitespace-nowrap` 防止文字换行 |
| 内边距 | `px-4 py-2.5` 水平 16px，垂直 10px |
| 字体 | `text-sm font-medium` 14px 中等粗细 |
| 默认态 | `text-muted-foreground` 次要文字色 |
| 悬停态 | `hover:text-foreground` 悬停时文字变深 |
| 选中态 | `text-primary` 品牌紫色 |
| 选中指示器 | 底部 `h-0.5 bg-primary` 2px 品牌色横条，`absolute bottom-0 left-0 right-0` |

**图标支持：** 可选 `icon` 字段，图标大小建议 `h-4 w-4`，颜色跟随文字状态。

---

### ModuleCard (模块卡片)

页面内的功能区块容器。

**使用方式：**

```tsx
<ModuleCard title="标题" description="描述" chips={['标签1', '标签2']}>
  {children}
</ModuleCard>
```

**设计规范：**

| 属性 | 规范 |
|------|------|
| 容器 | `dashboard-card p-5`，等价于 `rounded-xl border border-border/70 bg-white shadow-card` |
| 标题 | `text-sm font-semibold text-foreground` |
| 描述 | `mt-1 text-xs leading-5 text-muted-foreground` |
| 标签 Chips | `.soft-chip` 类，`inline-flex items-center gap-1 rounded-md border border-border/70 bg-white/90 px-2.5 py-1 text-[11px] font-medium text-muted-foreground` |

---

### DataTable (数据表格)

用于展示结构化数据，支持新建、导入、下载模板、编辑、删除操作。

**使用方式：**

```tsx
import DataTable, { type DataTableColumn, type DataTableRow } from '@/components/widgets/DataTable'

const COLUMNS: DataTableColumn[] = [
  { key: 'name', header: '名称', width: '30%' },
  { key: 'description', header: '描述' },
]

const DATA: DataTableRow[] = [
  { name: '示例', description: '这是一个示例' },
]

<DataTable
  columns={COLUMNS}
  data={DATA}
  onAdd={() => handleAdd()}
  onImport={() => handleImport()}
  onDownloadTemplate={() => handleDownload()}
  onEdit={(index) => handleEdit(index)}
  onDelete={(index) => handleDelete(index)}
  emptyText="暂无数据"
/>
```

**设计规范：**

| 元素 | 规范 |
|------|------|
| 表格容器 | `overflow-hidden rounded-xl border border-border/80 bg-white` |
| 表头 | `bg-muted/70 text-xs uppercase tracking-[0.12em] text-muted-foreground`，`px-4 py-3 font-medium` |
| 表体行 | `border-t border-border/70`，`px-4 py-3.5 text-foreground` |
| 操作按钮 | 编辑 `text-primary hover:text-primary/80`，删除 `text-destructive hover:text-destructive/80` |
| 操作按钮组 | `flex items-center gap-2` |
| 空状态 | `px-4 py-8 text-center text-muted-foreground` |

---

### Dialog (对话框)

用于表单填写、确认操作等场景。

**使用方式：**

```tsx
import Dialog from '@/components/widgets/Dialog'

<Dialog
  open={dialogOpen}
  onClose={() => setDialogOpen(false)}
  title="对话框标题"
  footer={
    <>
      <button onClick={() => setDialogOpen(false)}>取消</button>
      <button onClick={handleSave}>保存</button>
    </>
  }
>
  {dialogContent}
</Dialog>
```

**设计规范：**

| 元素 | 规范 |
|------|------|
| 遮罩 | `fixed inset-0 bg-black/40 backdrop-blur-sm` |
| 对话框 | `w-full max-w-md rounded-xl border border-border/80 bg-white shadow-elevated` |
| 头部 | `flex items-center justify-between border-b border-border/70 px-5 py-3` |
| 标题 | `text-sm font-semibold text-foreground` |
| 关闭按钮 | `flex h-7 w-7 items-center justify-center rounded-md`，悬停 `hover:bg-muted` |
| 内容区 | `px-5 py-4` |
| 底部区 | `flex items-center justify-end gap-2 border-t border-border/70 px-5 py-3` |
| 主要按钮 | `rounded-md bg-primary px-4 py-2 text-sm font-medium text-primary-foreground hover:bg-primary/90` |
| 次要按钮 | `rounded-md border border-border/70 bg-white px-4 py-2 text-sm font-medium text-foreground hover:bg-muted/50` |

---

### BindingCard (绑定状态卡片)

用于展示第三方账号绑定状态。

**使用方式：**

```tsx
<BindingCard
  status="bound" // 'bound' | 'unbound'
  account="xiaoyi_education"
  onBind={() => handleBind()}
/>
```

**设计规范：**

| 状态 | 规范 |
|------|------|
| 已绑定图标 | `bg-success/12 text-success` |
| 未绑定图标 | `bg-muted text-muted-foreground` |
| 已绑定标签 | `flex items-center gap-1.5 rounded-full bg-success/12 px-3 py-1.5 text-sm font-medium text-success` |
| 未绑定按钮 | `flex items-center gap-1.5 rounded-full bg-primary px-4 py-1.5 text-sm font-medium text-primary-foreground hover:bg-primary/90` |

---

### ReplyStyleSelector (回复风格选择器)

用于 AI 客服的回复风格单选配置。

**使用方式：**

```tsx
import ReplyStyleSelector, { type ReplyStyle } from '@/components/widgets/ReplyStyleSelector'

const [replyStyle, setReplyStyle] = useState<ReplyStyle>('business')

<ReplyStyleSelector value={replyStyle} onChange={setReplyStyle} />
```

**设计规范：**

| 状态 | 规范 |
|------|------|
| 选中态 | `border-primary bg-brand-soft text-primary`，标题 `text-primary`，描述 `text-primary/70` |
| 未选中态 | `border-border/70 bg-white text-foreground`，悬停 `hover:border-primary/50 hover:bg-muted/50` |
| 卡片布局 | `grid grid-cols-3 gap-2`，每项 `rounded-lg border px-3 py-2.5` |
| 标题 | `text-sm font-semibold` |
| 描述 | `mt-0.5 text-xs` |

---

## 布局规范

### 页面结构

```
DashboardShell
├── DashboardSidebar (左侧导航)
└── Main Content Area
    └── ModuleCard / Tabs + Content
```

### 间距系统

| 名称 | 值 | 用途 |
|------|-----|------|
| section gap | `space-y-5` | 页面级区块间距 |
| card padding | `p-5` | ModuleCard 内边距 |
| element gap | `gap-2` / `gap-3` / `gap-4` | 元素间距 |

---

## 样式规范

### 颜色使用

| 用途 | CSS 变量 | Tailwind 类 |
|------|----------|-------------|
| 主色 | `--primary` | `text-primary` / `bg-primary` |
| 成功 | `--success` | `text-success` / `bg-success` |
| 警告 | `--warning` | `text-warning` / `bg-warning` |
| 危险 | `--destructive` | `text-destructive` / `bg-destructive` |
| 边框 | `--border` | `border-border` |
| 背景 | `--background` | `bg-background` |
| 次要背景 | `--muted` | `bg-muted` |

### 圆角规范

| 尺寸 | Tailwind 类 | 用途 |
|------|-------------|------|
| sm | `rounded-md` | 按钮、输入框 |
| md | `rounded-lg` | Tab、卡片内元素 |
| lg | `rounded-xl` | ModuleCard、表格 |
| full | `rounded-full` | Badge、Chip |

### 字体规范

| 元素 | 规范 |
|------|------|
| 页面标题 | `text-base font-semibold` |
| 区块标题 | `text-sm font-semibold` |
| 正文 | `text-sm` |
| 辅助文字 | `text-xs` |
| 小标签 | `text-[11px]` / `text-[10px]` |

### 阴影规范

| 名称 | Tailwind 类 | 用途 |
|------|-------------|------|
| card | `shadow-card` | ModuleCard、表格 |
| elevated | `shadow-elevated` | Dialog、Dropdown |
| sidebar | `shadow-sidebar` | 侧边栏 |
