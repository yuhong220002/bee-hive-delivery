import type { LucideIcon } from 'lucide-react'

export type NavKey =
  | 'overview'
  | 'messages'
  | 'ai-settings'
  | 'users'
  | 'tags'
  | 'analytics'
  | 'campaigns'
  | 'strategyActivities'
  | 'strategyAnalysis'
  | 'operatorSummary'
  | 'operatorAnalysis'
  | 'account'
  | 'permissions'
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

export type KpiCard = {
  label: string
  value: string
  delta: string
  tone: 'success' | 'warning'
}

export type MessageRow = {
  name: string
  channel: string
  owner: string
  status: string
  priority: string
}

export type UserSegment = {
  label: string
  count: number
  color: string
}

export type TagRow = {
  name: string
  hits: string
  group: string
  trend: string
}

export type ServiceMode = 'ai' | 'manual'
export type SessionFilterKey = 'all' | 'manual' | 'highIntent' | 'highRisk'

export type MessageContentType = 'text' | 'image' | 'video'

export type ConversationMessage = {
  id: string
  sender: string
  role: 'customer' | 'ai' | 'agent'
  time: string
  type: MessageContentType
  content: string
  meta?: string
}

export type CustomerProfile = {
  name: string
  level: string
  city: string
  tags: string[]
  status: string
  mood: string
  intent: string
  stage: string
}

export type OrderProfile = {
  recommended: string[]
  purchased: string[]
  intended: string[]
}

export type ChatSession = {
  id: string
  title: string
  subtitle: string
  time: string
  unread?: number
  pinned?: boolean
  serviceMode: ServiceMode
  customerName: string
  customerAvatar: string
  badges: Array<'manual' | 'highIntent' | 'highRisk'>
  customerProfile: CustomerProfile
  orderProfile: OrderProfile
  messages: ConversationMessage[]
}
