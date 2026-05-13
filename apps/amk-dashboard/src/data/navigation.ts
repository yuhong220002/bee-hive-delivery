import {
  Bot,
  BriefcaseBusiness,
  ChartNoAxesCombined,
  LayoutDashboard,
  MessageSquareText,
  Settings2,
  ShieldCheck,
  Tags,
  Target,
  UserCircle2,
  Users,
} from 'lucide-react'
import type { NavGroup } from '@/types/dashboard'

export const NAV_GROUPS: NavGroup[] = [
  {
    title: '总览',
    items: [{ key: 'overview', path: '/', label: '总览', description: '查看客服、运营、策略与经营摘要', icon: LayoutDashboard }],
  },
  {
    title: 'AI客服',
    items: [
      { key: 'messages', path: '/messages', label: '消息管理', description: '会话处理、订单查询与人工接管', icon: MessageSquareText },
      { key: 'ai-settings', path: '/ai-settings', label: 'AI客服管理', description: '回复规则、知识范围与风险控制', icon: Bot },
    ],
  },
  {
    title: 'AI策略',
    items: [
      { key: 'users', path: '/users', label: '用户管理', description: '查看用户分层、来源和目标人群', icon: Users },
      { key: 'tags', path: '/tags', label: '标签管理', description: '管理标签资产、解释和命中热度', icon: Tags },
      { key: 'analytics', path: '/analytics', label: '运营分析', description: '查看触达、转化和人群表现', icon: ChartNoAxesCombined },
      { key: 'campaigns', path: '/campaigns', label: '活动管理', description: '管理活动执行、人群和触达计划', icon: Target },
    ],
  },
  {
    title: 'AI策略',
    items: [
      { key: 'strategyActivities', path: '/strategy/activities', label: '活动数据汇总', description: '聚合活动、人群与渠道结果数据', icon: ChartNoAxesCombined },
      { key: 'strategyAnalysis', path: '/strategy/analysis', label: '策略分析', description: '查看策略对比、异常和优化建议', icon: BriefcaseBusiness },
    ],
  },
  {
    title: 'AI操盘手',
    items: [
      { key: 'operatorSummary', path: '/operator/summary', label: '经营数据汇总', description: '汇总 CRM、ERP、订单和 BI 核心指标', icon: LayoutDashboard },
      { key: 'operatorAnalysis', path: '/operator/analysis', label: '经营分析', description: '查看问题归因、风险预警和动作建议', icon: BriefcaseBusiness },
    ],
  },
  {
    title: '系统',
    items: [
      { key: 'account', path: '/account', label: '账号信息', description: '查看当前账号、岗位和组织信息', icon: UserCircle2 },
      { key: 'permissions', path: '/permissions', label: '权限管理', description: '管理角色、成员、菜单和数据范围', icon: ShieldCheck },
      { key: 'settings', path: '/settings', label: '设置', description: '维护 AI、知识、接口和规则配置', icon: Settings2 },
    ],
  },
]

export const FLAT_NAV_ITEMS = NAV_GROUPS.flatMap((group) => group.items)

export function findNavItemByPath(pathname: string) {
  return FLAT_NAV_ITEMS.find((item) => item.path === pathname) ?? FLAT_NAV_ITEMS[0]
}
