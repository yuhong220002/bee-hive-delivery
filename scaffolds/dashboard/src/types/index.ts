import type { LucideIcon } from 'lucide-react'

export type NavKey =
  | 'overview'
  | 'page1'
  | 'page2'
  | 'page3'
  | 'settings'

export type ViewState = 'success' | 'loading' | 'error'

export type NavItem = {
  key: NavKey
  path: string
  label: string
  description: string
  icon: LucideIcon
}

export type NavGroup = {
  title: string
  items: NavItem[]
}
