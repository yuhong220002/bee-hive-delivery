import {
  BarChart3,
  BookOpen,
  Bot,
  GitBranch,
  LayoutDashboard,
  Megaphone,
  MessageSquareText,
  Package,
  Plug,
  RefreshCw,
  Settings,
  ShieldCheck,
  ShoppingCart,
  Tags,
  TrendingUp,
  UserCircle2,
  Users,
} from 'lucide-react'
import type { NavGroup } from '@/types'

export const NAV_GROUPS: NavGroup[] = [
  {
    title: '工作台',
    items: [
      { key: 'overview', path: '/', label: '总览', description: '全局运营状态', icon: LayoutDashboard },
      { key: 'stats', path: '/stats', label: '数据统计', description: '核心运营指标与趋势', icon: BarChart3 },
    ],
  },
  {
    title: 'AI客服',
    items: [
      { key: 'messages', path: '/messages', label: '消息管理', description: '会话处理与接待状态', icon: MessageSquareText },
      { key: 'ai-settings', path: '/ai-settings', label: 'AI客服管理', description: '回复策略与接管规则', icon: Bot },
      { key: 'ai-rules', path: '/ai-settings/rules', label: '规则匹配', description: '消息路由与匹配规则', icon: GitBranch },
      { key: 'ai-knowledge', path: '/ai-settings/knowledge', label: 'FAQ知识库', description: 'FAQ标准问答', icon: BookOpen },
      { key: 'ai-handover', path: '/ai-settings/handover', label: '转人工设置', description: '人工客服与转接配置', icon: ShieldCheck },
    ],
  },
  {
    title: '客户与数据管理',
    items: [
      { key: 'users', path: '/users', label: '用户管理', description: '用户分层与活跃跟进', icon: Users },
      { key: 'tags', path: '/tags', label: '标签管理', description: '标签体系与命中热度', icon: Tags },
      { key: 'ai-products', path: '/ai-settings/products', label: '商品管理', description: '商品信息与定价', icon: Package },
      { key: 'orders', path: '/orders', label: '订单管理', description: '订单查询与状态跟踪', icon: ShoppingCart },
    ],
  },
  {
    title: 'AI策略',
    items: [
      { key: 'analytics', path: '/analytics', label: '运营分析', description: '触达、转化与趋势洞察', icon: TrendingUp },
      { key: 'outreach', path: '/outreach', label: '用户触达', description: '多渠道触达任务管理', icon: Megaphone },
    ],
  },
  {
    title: '内部页面',
    items: [
      {
        key: 'internal-model-sync',
        path: '/internal/model-sync',
        label: '模型同步',
        description: '手动同步 Models.dev 元数据',
        icon: RefreshCw,
      },
      {
        key: 'internal-juzi-agent-binding',
        path: '/internal/juzi-agent-bindings',
        label: 'Juzi模型绑定',
        description: '管理 Juzi 账号绑定的 AI 模型',
        icon: Bot,
      },
      {
        key: 'internal-ai-config',
        path: '/internal/ai-config',
        label: 'AI 配置管理',
        description: '管理 AI Agent、Persona、回复风格和工具',
        icon: Settings,
      },
      {
        key: 'internal-api-management',
        path: '/internal/api-management',
        label: 'API管理',
        description: '甲方数据接口与每日同步',
        icon: Plug,
      },
    ],
  },
  {
    title: '系统',
    items: [
      { key: 'profile', path: '/profile', label: '用户信息', description: '账号与组织资料', icon: UserCircle2 },
      { key: 'usage-stats', path: '/usage-stats', label: '使用统计', description: '消息用量与统计', icon: BarChart3 },
      { key: 'permissions', path: '/permissions', label: '权限管理', description: '角色、成员与权限范围', icon: ShieldCheck },
    ],
  },
]

export const FLAT_NAV_ITEMS = NAV_GROUPS.flatMap((group) => group.items)

export function findNavItemByPath(pathname: string) {
  return FLAT_NAV_ITEMS.find((item) => item.path === pathname) ?? FLAT_NAV_ITEMS[0]
}
