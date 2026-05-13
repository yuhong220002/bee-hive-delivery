import type { LucideIcon } from 'lucide-react'

export type NavKey =
  | 'overview'
  | 'stats'
  | 'messages'
  | 'ai-settings'
  | 'ai-knowledge'
  | 'ai-products'
  | 'ai-handover'
  | 'ai-rules'
  | 'users'
  | 'tags'
  | 'analytics'
  | 'outreach'
  | 'internal-model-sync'
  | 'internal-juzi-agent-binding'
  | 'internal-ai-config'
  | 'internal-api-management'
  | 'profile'
  | 'usage-stats'
  | 'permissions'
  | 'orders'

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

export type InboxConversationFilterKey = SessionFilterKey

export type ConversationType = 'PRIVATE' | 'GROUP'
export type InboxConversationServiceMode = 'AI' | 'MANUAL'
export type QueueType = 'AI_QUEUE' | 'MANUAL_QUEUE' | 'BLACKLIST'
export type MessageDirection = 'INBOUND' | 'OUTBOUND'
export type SenderRole = 'CUSTOMER' | 'AI' | 'AGENT' | 'SYSTEM'
export type MessageType = 'TEXT' | 'IMAGE' | 'VOICE' | 'VIDEO' | 'LINK' | 'RECALL' | 'SYSTEM' | 'UNKNOWN'

export type PageResponse<T> = {
  content: T[]
  pageable: {
    number: number
    size: number
    sort?: {
      sorted: boolean
      unsorted: boolean
      empty: boolean
    }
    offset?: number
    pageNumber?: number
    numberOfElements?: number
    empty?: boolean
  }
  pageNumber: number
  size: number
  totalSize: number
  totalPages: number
  numberOfElements: number
  empty: boolean
}

export type InboxConversationResponse = {
  id: string
  conversationKey: string
  customerKey: string
  chatId: string
  botId: string
  conversationType: ConversationType
  title: string
  subtitle: string
  avatar: string | null
  lastMessageId: string
  lastMessageAt: number
  lastMessagePreview: string
  unreadCount: number
  pinned: boolean
  serviceMode: InboxConversationServiceMode
  queueType: QueueType
  assignedAgentId: string | null
  manualTakeoverUntil: number | null
  riskFlagsJson: string | null
  intentFlagsJson: string | null
}

export type InboxConversation = Omit<InboxConversationResponse, 'serviceMode'> & {
  serviceMode: ServiceMode
}

export type ChatMessageResponse = {
  id: string
  conversationKey: string
  direction: MessageDirection
  senderRole: SenderRole
  senderName: string
  messageType: MessageType
  textContent: string | null
  structuredContentJson: string | null
  mediaJson: string | null
  occurredAt: number
  recalled: boolean
}

export type ChatMessageItem = ChatMessageResponse

export type InboxSendAttemptStatus = 'PENDING' | 'ACCEPTED' | 'SENT' | 'FAILED'

export type InboxSendAttemptResponse = {
  attemptId: string
  conversationKey: string
  idempotencyKey: string
  status: InboxSendAttemptStatus
  providerRequestId: string | null
  providerMessageId: string | null
  chatMessageId: string | null
  failureCode: string | null
  failureMessage: string | null
  acceptedAt: number | null
  sentAt: number | null
}

export type InboxSendAttempt = InboxSendAttemptResponse

export type InboxSidebarClaimState = 'unclaimed' | 'claimed'
export type InboxSidebarInsightState = 'pending' | 'ready' | 'failed' | 'stale' | 'skipped'
export type InboxSidebarSuggestedRepliesState = 'hidden' | 'pending' | 'ready' | 'failed' | 'stale'

export type InboxSidebarProfile = {
  displayName: string | null
  avatar: string | null
  tags: string | null
  level: string | null
  mood: string | null
  intent: string | null
  stage: string | null
  status: string | null
}

export type InboxSidebarInsight = {
  state: InboxSidebarInsightState
  payload: string | null
}

export type InboxSidebarSuggestedReplies = {
  state: InboxSidebarSuggestedRepliesState
  payload: string | null
}

export type InboxSidebarStatus = {
  conversationKey: string
  customerKey: string
  claimState: InboxSidebarClaimState
  insightRevisionKey: string | null
  suggestionRevisionKey: string | null
  failureReason: string | null
  generatedAt: number | null
  lastTriggeredAt: number | null
  expiresAt: number | null
}

export type InboxSidebarSnapshotResponse = {
  profile: InboxSidebarProfile
  insight: InboxSidebarInsight
  suggestedReplies: InboxSidebarSuggestedReplies
  status: InboxSidebarStatus
}

export const INBOX_SIDEBAR_TEST_IDS = {
  profileCard: 'sidebar-profile-card',
  orderPlaceholder: 'sidebar-order-placeholder',
  insightSection: 'sidebar-insight-section',
  suggestionsSection: 'sidebar-suggestions-section',
  refreshBadge: 'sidebar-refresh-badge',
} as const

export type InboxWebSocketCommandType =
  | 'authenticate'
  | 'resume'
  | 'fetch_conversations'
  | 'fetch_conversation_detail'
  | 'fetch_messages'
  | 'fetch_sidebar_snapshot'
  | 'mark_read'
  | 'takeover_conversation'
  | 'release_conversation'
  | 'pin_conversation'
  | 'blacklist_conversation'
  | 'send_message'
  | 'refresh_sidebar_insight'
  | 'refresh_sidebar_suggestions'

export type InboxWebSocketCommand<TPayload extends Record<string, unknown> = Record<string, unknown>> = {
  type: InboxWebSocketCommandType
  clientCommandId: string
  timestamp: number
  payload: TPayload
}

export type InboxWebSocketAck<TPayload = unknown> = {
  type: 'ack'
  clientCommandId: string
  status: number
  message: string
  errorCode?: string | null
  payload: TPayload | null
}

export type InboxWebSocketSidebarStatusEventPayload = {
  conversationKey: string
  insightStatus: InboxSidebarInsightState
  suggestionStatus: InboxSidebarSuggestedRepliesState
  insightRevisionKey: string | null
  suggestionRevisionKey: string | null
  generatedAt: number | null
}

export type InboxWebSocketEventType =
  | 'conversation_updated'
  | 'message_created'
  | 'message_send_status_changed'
  | 'sidebar_invalidated'
  | 'sidebar_ready'
  | 'sidebar_failed'

export type InboxWebSocketEventPayloadMap = {
  conversation_updated: {
    conversationKey: string
    conversation: InboxConversationResponse
  }
  message_created: {
    conversationKey: string
    messageId: string
    message: ChatMessageResponse
  }
  message_send_status_changed: {
    conversationKey: string
    attemptId: string
    messageId: string | null
    attempt: InboxSendAttemptResponse
  }
  sidebar_invalidated: InboxWebSocketSidebarStatusEventPayload
  sidebar_ready: InboxWebSocketSidebarStatusEventPayload
  sidebar_failed: InboxWebSocketSidebarStatusEventPayload
}

export type InboxWebSocketEvent<TEventType extends InboxWebSocketEventType = InboxWebSocketEventType> = {
  type: 'event'
  eventType: TEventType
  eventId?: string | null
  cursor: string
  timestamp: number
  relatedClientCommandId?: string | null
  payload: InboxWebSocketEventPayloadMap[TEventType]
}

export type InboxWebSocketAuthenticatePayload = {
  token: string
}

export type InboxWebSocketAuthenticateAckPayload = {
  user: {
    id: string
    username: string
    tenantId: string
  }
}

export type InboxWebSocketResumePayload = {
  cursor: string
}

export type InboxWebSocketResumeAckPayload = {
  cursor: string
  replayedCount: number
}

export type InboxWebSocketConversationKeyPayload = {
  conversationKey: string
}

export type InboxWebSocketSidebarRefreshPayload = {
  conversationKey: string
  reason: 'manual_refresh'
}

export type InboxWebSocketFetchConversationsPayload = {
  page: number
  size: number
  queueType?: QueueType
  serviceMode?: InboxConversationServiceMode
  intentFlagged?: boolean
  riskFlagged?: boolean
  keyword?: string
  botId?: string
}

export type InboxWebSocketTakeoverConversationPayload = {
  conversationKey: string
  manualTakeoverUntil?: number
  reason?: string
}

export type InboxWebSocketStateReasonPayload = {
  conversationKey: string
  reason?: string
}

export type InboxWebSocketPinConversationPayload = {
  conversationKey: string
  pinned: boolean
  reason?: string
}

export type InboxWebSocketBlacklistConversationPayload = {
  conversationKey: string
  blacklisted: boolean
  reason?: string
}

export type InboxWebSocketSendMessagePayload = {
  conversationKey: string
  text: string
  idempotencyKey: string
}

export type ChatMessageListResponse = {
  items: ChatMessageResponse[]
  hasMore: boolean
}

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

export type WecomOnlineStatus = 'online' | 'offline'

export type WecomAccount = {
  id: string
  name: string
  avatar?: string
  alias?: string
  onlineStatus: WecomOnlineStatus
  managedAccount?: {
    name: string
    userId: string
  }
  boundAt: string
  lastActiveAt?: string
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
