import {
  Bot,
  LayoutDashboard,
  MessageSquareText,
  ShieldCheck,
  Tags,
  TrendingUp,
  UserCircle2,
  Users,
  Megaphone,
} from 'lucide-react'
import type { NavGroup } from '@/types/dashboard'

export const NAV_GROUPS: NavGroup[] = [
  {
    title: '工作台',
    items: [{ key: 'overview', path: '/', label: '总览', description: '全局运营状态', icon: LayoutDashboard }],
  },
  {
    title: 'AI客服',
    items: [
      { key: 'messages', path: '/messages', label: '消息管理', description: '会话处理与接待状态', icon: MessageSquareText },
      { key: 'ai-settings', path: '/ai-settings', label: 'AI客服管理', description: '回复策略与接管规则', icon: Bot },
    ],
  },
  {
    title: 'AI策略',
    items: [
      { key: 'users', path: '/users', label: '用户管理', description: '用户分层与活跃跟进', icon: Users },
      { key: 'tags', path: '/tags', label: '标签管理', description: '标签体系与命中热度', icon: Tags },
      { key: 'analytics', path: '/analytics', label: '运营分析', description: '触达、转化与趋势洞察', icon: TrendingUp },
      { key: 'outreach', path: '/outreach', label: '用户触达', description: '多渠道触达任务管理', icon: Megaphone },
    ],
  },
  {
    title: '系统',
    items: [
      { key: 'profile', path: '/profile', label: '用户信息', description: '账号与组织资料', icon: UserCircle2 },
      { key: 'permissions', path: '/permissions', label: '权限管理', description: '角色、成员与权限范围', icon: ShieldCheck },
    ],
  },
]

export const FLAT_NAV_ITEMS = NAV_GROUPS.flatMap((group) => group.items)

export function findNavItemByPath(pathname: string) {
  return FLAT_NAV_ITEMS.find((item) => item.path === pathname) ?? FLAT_NAV_ITEMS[0]
}
