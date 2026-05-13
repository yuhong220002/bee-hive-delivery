import { LayoutDashboard, Settings } from 'lucide-react'
import type { NavGroup } from '@/types'

export const NAV_GROUPS: NavGroup[] = [
  {
    title: '工作台',
    items: [{ key: 'overview', path: '/', label: '总览', description: '全局概览', icon: LayoutDashboard }],
  },
  {
    title: '页面',
    items: [
      { key: 'page1', path: '/page1', label: '页面1', description: '页面1描述', icon: LayoutDashboard },
      { key: 'page2', path: '/page2', label: '页面2', description: '页面2描述', icon: LayoutDashboard },
      { key: 'page3', path: '/page3', label: '页面3', description: '页面3描述', icon: LayoutDashboard },
    ],
  },
  {
    title: '系统',
    items: [{ key: 'settings', path: '/settings', label: '设置', description: '系统设置', icon: Settings }],
  },
]
