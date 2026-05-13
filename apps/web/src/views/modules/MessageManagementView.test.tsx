import { cleanup, fireEvent, render, screen, waitFor, within } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import type {
  ChatMessageItem,
  InboxConversation,
  InboxSidebarSnapshotResponse,
  InboxSendAttempt,
  InboxWebSocketEvent,
  PageResponse,
} from '@/types'

type InboxConnectionState = 'idle' | 'connecting' | 'connected' | 'disconnected'

const {
  connectInboxRealtimeMock,
  fetchConversationsMock,
  fetchMessagesMock,
  refreshSidebarInsightMock,
  refreshSidebarSuggestionsMock,
  fetchSidebarSnapshotMock,
  markAsReadMock,
  pinConversationMock,
  releaseConversationMock,
  sendMessageMock,
  subscribeInboxConnectionStateMock,
  subscribeInboxEventsMock,
  takeoverConversationMock,
} = vi.hoisted(() => ({
  connectInboxRealtimeMock: vi.fn(),
  fetchConversationsMock: vi.fn(),
  fetchMessagesMock: vi.fn(),
  refreshSidebarInsightMock: vi.fn(),
  refreshSidebarSuggestionsMock: vi.fn(),
  fetchSidebarSnapshotMock: vi.fn(),
  markAsReadMock: vi.fn(),
  pinConversationMock: vi.fn(),
  releaseConversationMock: vi.fn(),
  sendMessageMock: vi.fn(),
  subscribeInboxConnectionStateMock: vi.fn(),
  subscribeInboxEventsMock: vi.fn(),
  takeoverConversationMock: vi.fn(),
}))

vi.mock('@/data/dashboard', () => ({
  get CHAT_SESSIONS() {
    throw new Error('MessageManagementView should not depend on CHAT_SESSIONS during websocket migration')
  },
}))

vi.mock('@/lib/api/inbox', () => ({
  connectInboxRealtime: connectInboxRealtimeMock,
  fetchConversations: fetchConversationsMock,
  fetchMessages: fetchMessagesMock,
  markAsRead: markAsReadMock,
  pinConversation: pinConversationMock,
  releaseConversation: releaseConversationMock,
  sendMessage: sendMessageMock,
  subscribeInboxConnectionState: subscribeInboxConnectionStateMock,
  subscribeInboxEvents: subscribeInboxEventsMock,
  takeoverConversation: takeoverConversationMock,
}))

vi.mock('@/lib/api/inboxSidebarApi', () => ({
  fetchSidebarSnapshot: fetchSidebarSnapshotMock,
  refreshSidebarInsight: refreshSidebarInsightMock,
  refreshSidebarSuggestions: refreshSidebarSuggestionsMock,
  getInboxSidebarStatusPayload: (event: InboxWebSocketEvent) => event.payload,
  getInboxSidebarStatusRevision: (status: {
    insightRevisionKey: string | null
    suggestionRevisionKey: string | null
    generatedAt: number | null
  }) => {
    if (status.insightRevisionKey === null && status.suggestionRevisionKey === null && status.generatedAt === null) {
      return null
    }

    return [status.insightRevisionKey ?? '', status.suggestionRevisionKey ?? '', status.generatedAt ?? ''].join('::')
  },
  isInboxSidebarStatusEvent: (event: InboxWebSocketEvent) => ['sidebar_invalidated', 'sidebar_ready', 'sidebar_failed'].includes(event.eventType),
}))

import MessageManagementView from './MessageManagementView'

let inboxEventListener: ((event: InboxWebSocketEvent) => void) | null = null
let inboxConnectionStateListener: ((state: InboxConnectionState) => void) | null = null

function buildConversation(overrides: Partial<InboxConversation> = {}): InboxConversation {
  const key = overrides.conversationKey ?? overrides.id ?? 'conversation-1'

  return {
    id: overrides.id ?? key,
    conversationKey: key,
    customerKey: overrides.customerKey ?? `customer-${key}`,
    chatId: overrides.chatId ?? `chat-${key}`,
    botId: overrides.botId ?? 'bot-1',
    conversationType: overrides.conversationType ?? 'PRIVATE',
    title: overrides.title ?? key,
    subtitle: overrides.subtitle ?? `${key} subtitle`,
    avatar: overrides.avatar ?? key.slice(0, 1).toUpperCase(),
    lastMessageId: overrides.lastMessageId ?? `message-${key}`,
    lastMessageAt: overrides.lastMessageAt ?? 1713168000000,
    lastMessagePreview: overrides.lastMessagePreview ?? `${key} preview`,
    unreadCount: overrides.unreadCount ?? 0,
    pinned: overrides.pinned ?? false,
    serviceMode: overrides.serviceMode ?? 'ai',
    queueType: overrides.queueType ?? 'AI_QUEUE',
    assignedAgentId: overrides.assignedAgentId ?? null,
    manualTakeoverUntil: overrides.manualTakeoverUntil ?? null,
    riskFlagsJson: overrides.riskFlagsJson ?? null,
    intentFlagsJson: overrides.intentFlagsJson ?? null,
  }
}

function buildPage(content: InboxConversation[]): PageResponse<InboxConversation> {
  return {
    content,
    pageable: {
      number: 0,
      size: 20,
      sort: {
        sorted: true,
        unsorted: false,
        empty: false,
      },
    },
    pageNumber: 0,
    size: 20,
    totalSize: content.length,
    totalPages: 1,
    numberOfElements: content.length,
    empty: content.length === 0,
  }
}

function buildMessage(overrides: Partial<ChatMessageItem> = {}): ChatMessageItem {
  const id = overrides.id ?? 'message-1'

  return {
    id,
    conversationKey: overrides.conversationKey ?? 'conversation-1',
    direction: overrides.direction ?? 'INBOUND',
    senderRole: overrides.senderRole ?? 'CUSTOMER',
    senderName: overrides.senderName ?? '客户',
    messageType: overrides.messageType ?? 'TEXT',
    textContent: overrides.textContent ?? '默认消息',
    structuredContentJson: overrides.structuredContentJson ?? null,
    mediaJson: overrides.mediaJson ?? null,
    occurredAt: overrides.occurredAt ?? 1713168000000,
    recalled: overrides.recalled ?? false,
  }
}

function buildSendAttempt(overrides: Partial<InboxSendAttempt> = {}): InboxSendAttempt {
  return {
    attemptId: overrides.attemptId ?? 'attempt-1',
    conversationKey: overrides.conversationKey ?? 'conversation-1',
    idempotencyKey: overrides.idempotencyKey ?? 'req-1',
    status: overrides.status ?? 'SENT',
    providerRequestId: overrides.providerRequestId ?? 'provider-1',
    providerMessageId: overrides.providerMessageId ?? null,
    chatMessageId: overrides.chatMessageId ?? 'chat-msg-1',
    failureCode: overrides.failureCode ?? null,
    failureMessage: overrides.failureMessage ?? null,
    acceptedAt: overrides.acceptedAt ?? 1713168000000,
    sentAt: overrides.sentAt ?? 1713168001000,
  }
}

function buildSidebarSnapshot(overrides: {
  conversationKey?: string
  displayName?: string
  avatar?: string | null
  tags?: string | null
  level?: string | null
  mood?: string | null
  intent?: string | null
  stage?: string | null
  profileStatus?: string | null
  insightState?: InboxSidebarSnapshotResponse['insight']['state']
  insightPayload?: string | null
  suggestionState?: InboxSidebarSnapshotResponse['suggestedReplies']['state']
  suggestionPayload?: string | null
  insightRevisionKey?: string | null
  suggestionRevisionKey?: string | null
  generatedAt?: number | null
  claimState?: InboxSidebarSnapshotResponse['status']['claimState']
  failureReason?: string | null
} = {}): InboxSidebarSnapshotResponse {
  const conversationKey = overrides.conversationKey ?? 'conversation-1'

  return {
    profile: {
      displayName: overrides.displayName ?? `侧边栏-${conversationKey}`,
      avatar: overrides.avatar ?? null,
      tags: overrides.tags ?? '[]',
      level: overrides.level ?? null,
      mood: overrides.mood ?? null,
      intent: overrides.intent ?? null,
      stage: overrides.stage ?? null,
      status: overrides.profileStatus ?? 'active',
    },
    insight: {
      state: overrides.insightState ?? 'ready',
      payload: overrides.insightPayload ?? null,
    },
    suggestedReplies: {
      state: overrides.suggestionState ?? 'hidden',
      payload: overrides.suggestionPayload ?? null,
    },
    status: {
      conversationKey,
      customerKey: `customer-${conversationKey}`,
      claimState: overrides.claimState ?? 'unclaimed',
      insightRevisionKey: overrides.insightRevisionKey ?? 'insight-rev-1',
      suggestionRevisionKey: overrides.suggestionRevisionKey ?? 'suggestion-rev-1',
      failureReason: overrides.failureReason ?? null,
      generatedAt: overrides.generatedAt ?? 1711612810000,
      lastTriggeredAt: 1711612810000,
      expiresAt: null,
    },
  }
}

type SidebarEventType = 'sidebar_invalidated' | 'sidebar_ready' | 'sidebar_failed'

function buildSidebarEvent<TEventType extends SidebarEventType>(
  eventType: TEventType,
  overrides: Partial<InboxWebSocketEvent<TEventType>['payload']> = {},
): InboxWebSocketEvent<TEventType> {
  return {
    type: 'event',
    eventType,
    cursor: `${Date.now()}`,
    timestamp: 1711612815000,
    payload: {
      conversationKey: overrides.conversationKey ?? 'conversation-1',
      insightStatus: overrides.insightStatus ?? 'stale',
      suggestionStatus: overrides.suggestionStatus ?? 'hidden',
      insightRevisionKey: overrides.insightRevisionKey ?? 'insight-rev-1',
      suggestionRevisionKey: overrides.suggestionRevisionKey ?? 'suggestion-rev-1',
      generatedAt: overrides.generatedAt ?? 1711612810000,
    } as InboxWebSocketEvent<TEventType>['payload'],
  }
}

function createDeferred<T>() {
  let resolve!: (value: T) => void
  let reject!: (reason?: unknown) => void
  const promise = new Promise<T>((res, rej) => {
    resolve = res
    reject = rej
  })

  return { promise, resolve, reject }
}

function emitInboxEvent(event: InboxWebSocketEvent) {
  inboxEventListener?.(event)
}

function emitConnectionState(state: InboxConnectionState) {
  inboxConnectionStateListener?.(state)
}

function expectTransientSendState(localDraftId: string, state: 'sending' | 'failed' | 'sent') {
  expect(screen.getByTestId(`transient-message-${localDraftId}`).getAttribute('data-send-state')).toBe(state)
}

function buildAckFailure(message: string, errorCode?: string) {
  return Object.assign(new Error(message), errorCode ? { errorCode } : {})
}

describe('MessageManagementView', () => {
  const originalFetch = globalThis.fetch
  const originalScrollIntoView = Element.prototype.scrollIntoView
  let scrollIntoViewMock: ReturnType<typeof vi.fn>

  beforeEach(() => {
    inboxEventListener = null
    inboxConnectionStateListener = null

    connectInboxRealtimeMock.mockReset()
    fetchConversationsMock.mockReset()
    fetchMessagesMock.mockReset()
    refreshSidebarInsightMock.mockReset()
    refreshSidebarSuggestionsMock.mockReset()
    fetchSidebarSnapshotMock.mockReset()
    markAsReadMock.mockReset()
    pinConversationMock.mockReset()
    releaseConversationMock.mockReset()
    sendMessageMock.mockReset()
    subscribeInboxConnectionStateMock.mockReset()
    subscribeInboxEventsMock.mockReset()
    takeoverConversationMock.mockReset()

    subscribeInboxEventsMock.mockImplementation((listener: (event: InboxWebSocketEvent) => void) => {
      inboxEventListener = listener
      return () => {
        if (inboxEventListener === listener) {
          inboxEventListener = null
        }
      }
    })

    subscribeInboxConnectionStateMock.mockImplementation((listener: (state: InboxConnectionState) => void) => {
      inboxConnectionStateListener = listener
      listener('idle')
      return () => {
        if (inboxConnectionStateListener === listener) {
          inboxConnectionStateListener = null
        }
      }
    })

    connectInboxRealtimeMock.mockImplementation(async () => {
      emitConnectionState('connecting')
      emitConnectionState('connected')
    })

    fetchMessagesMock.mockResolvedValue({ items: [], hasMore: false })
    fetchSidebarSnapshotMock.mockResolvedValue(buildSidebarSnapshot())
    refreshSidebarInsightMock.mockResolvedValue(buildSidebarSnapshot())
    refreshSidebarSuggestionsMock.mockResolvedValue(buildSidebarSnapshot())
    markAsReadMock.mockImplementation(async (conversationKey: string) => buildConversation({
      conversationKey,
      title: conversationKey === 'alpha' ? 'Alpha' : conversationKey === 'beta' ? 'Beta' : conversationKey,
      unreadCount: 0,
    }))
    pinConversationMock.mockImplementation(async (conversationKey: string, pinned: boolean) => buildConversation({
      conversationKey,
      title: conversationKey === 'alpha' ? 'Alpha' : conversationKey,
      pinned,
      lastMessageAt: pinned ? 1713170000000 : 1713168000000,
    }))
    releaseConversationMock.mockImplementation(async (conversationKey: string) => buildConversation({
      conversationKey,
      title: conversationKey === 'alpha' ? 'Alpha' : conversationKey,
      serviceMode: 'ai',
    }))
    sendMessageMock.mockResolvedValue(buildSendAttempt({ conversationKey: 'alpha', idempotencyKey: 'req-send' }))
    takeoverConversationMock.mockImplementation(async (conversationKey: string) => buildConversation({
      conversationKey,
      title: conversationKey === 'alpha' ? 'Alpha' : conversationKey,
      serviceMode: 'manual',
    }))

    scrollIntoViewMock = vi.fn()
    Element.prototype.scrollIntoView = scrollIntoViewMock

    globalThis.fetch = vi.fn()
  })

  afterEach(() => {
    cleanup()
    vi.useRealTimers()
    globalThis.fetch = originalFetch
    Element.prototype.scrollIntoView = originalScrollIntoView
  })

  it('loads the initial websocket snapshot and renders the claimed sidebar content', async () => {
    const alpha = buildConversation({ conversationKey: 'alpha', title: '真实客户A', unreadCount: 2, lastMessageAt: 1713169000000 })
    const beta = buildConversation({ conversationKey: 'beta', title: '真实客户B', lastMessageAt: 1713168000000 })
    fetchConversationsMock.mockResolvedValue(buildPage([alpha, beta]))
    fetchMessagesMock.mockResolvedValue({
      items: [buildMessage({ id: 'alpha-msg', conversationKey: 'alpha', textContent: '欢迎来到时间线' })],
      hasMore: false,
    })
    fetchSidebarSnapshotMock.mockResolvedValueOnce(buildSidebarSnapshot({
      conversationKey: 'alpha',
      displayName: '客户张三',
      tags: '["VIP","复购"]',
      level: 'VIP',
      mood: 'urgent',
      intent: 'logistics',
      stage: 'fulfillment',
      claimState: 'claimed',
      insightPayload: '{"summary":"客户正在催发货","riskFlags":["delivery_risk"],"reasonQuotes":["什么时候发货"]}',
      suggestionState: 'ready',
      suggestionPayload: '[{"text":"我先帮您核对订单进度，并马上同步结果。","toneLabel":"安抚","useWhen":"客户首次催发货","notFor":"客户明确要求退款"}]',
    }))

    render(<MessageManagementView />)

    await waitFor(() => {
      expect(connectInboxRealtimeMock).toHaveBeenCalledTimes(1)
      expect(fetchConversationsMock).toHaveBeenCalledWith({ filter: undefined })
      expect(fetchMessagesMock).toHaveBeenCalledWith('alpha')
      expect(fetchSidebarSnapshotMock).toHaveBeenCalledWith('alpha')
      expect(screen.getByTestId('conversation-row-alpha')).toBeTruthy()
      expect(screen.getByText('欢迎来到时间线')).toBeTruthy()
      expect(screen.getByTestId('sidebar-profile-card')).toBeTruthy()
      expect(screen.getByText('客户张三')).toBeTruthy()
      expect(within(screen.getByTestId('sidebar-profile-card')).getByText('urgent')).toBeTruthy()
      expect(within(screen.getByTestId('sidebar-profile-card')).getByText('logistics')).toBeTruthy()
      expect(within(screen.getByTestId('sidebar-profile-card')).getByText('fulfillment')).toBeTruthy()
      expect(within(screen.getByTestId('sidebar-profile-card')).getByText('复购')).toBeTruthy()
      expect(screen.getByText('客户正在催发货')).toBeTruthy()
      expect(screen.getByText('“什么时候发货”')).toBeTruthy()
      expect(screen.getByTestId('sidebar-suggestion-item-0')).toBeTruthy()
      expect(screen.getByText('我先帮您核对订单进度，并马上同步结果。')).toBeTruthy()
      expect(screen.getByText('订单信息即将上线。')).toBeTruthy()
      expect(screen.getByTestId('sidebar-refresh-suggestions').hasAttribute('disabled')).toBe(false)
      expect(screen.getByTestId('message-management-sidebar').getAttribute('data-sidebar-loaded')).toBe('true')
      expect(screen.getByTestId('message-management-sidebar').getAttribute('data-sidebar-stale')).toBe('false')
    })

    expect(globalThis.fetch).not.toHaveBeenCalled()
  })

  it('renders hidden suggestions for unclaimed conversations and disables suggestion refresh', async () => {
    const alpha = buildConversation({ conversationKey: 'alpha', title: 'Alpha' })
    fetchConversationsMock.mockResolvedValue(buildPage([alpha]))
    fetchMessagesMock.mockResolvedValue({ items: [], hasMore: false })
    fetchSidebarSnapshotMock.mockResolvedValue(buildSidebarSnapshot({
      conversationKey: 'alpha',
      claimState: 'unclaimed',
      insightState: 'pending',
      suggestionState: 'ready',
      insightPayload: null,
      suggestionPayload: '[{"text":"这条旧建议不应展示","toneLabel":"旧数据","useWhen":"任何时候","notFor":"永不"}]',
    }))

    render(<MessageManagementView />)

    await waitFor(() => {
      expect(screen.getByTestId('sidebar-order-placeholder')).toBeTruthy()
      expect(screen.getByTestId('sidebar-suggestions-section')).toBeTruthy()
      expect(screen.getByText('接管后可生成建议话术。')).toBeTruthy()
      expect(screen.getByTestId('sidebar-refresh-suggestions').hasAttribute('disabled')).toBe(true)
    })

    expect(screen.queryByTestId('sidebar-suggestion-item-0')).toBeNull()
    expect(screen.queryByText('这条旧建议不应展示')).toBeNull()
  })

  it('shows stale and failed sidebar states while keeping cached content visible', async () => {
    const alpha = buildConversation({ conversationKey: 'alpha', title: 'Alpha', serviceMode: 'manual' })
    fetchConversationsMock.mockResolvedValue(buildPage([alpha]))
    fetchMessagesMock.mockResolvedValue({ items: [], hasMore: false })
    fetchSidebarSnapshotMock.mockResolvedValue(buildSidebarSnapshot({
      conversationKey: 'alpha',
      claimState: 'claimed',
      insightState: 'stale',
      insightPayload: '{"summary":"旧洞察仍可展示","riskFlags":["refund_risk"],"reasonQuotes":["我想退款"]}',
      suggestionState: 'failed',
      suggestionPayload: '[{"text":"先帮您核对订单和退款条件。","toneLabel":"承接","useWhen":"客户先咨询退款","notFor":"已经确认无法退款"}]',
      failureReason: '模型超时',
    }))

    render(<MessageManagementView />)

    await waitFor(() => {
      expect(screen.getByTestId('sidebar-order-placeholder')).toBeTruthy()
      expect(screen.getByTestId('sidebar-refresh-badge')).toBeTruthy()
      expect(screen.getByText('旧洞察仍可展示')).toBeTruthy()
      expect(screen.getByText('refund_risk')).toBeTruthy()
      expect(screen.getByText('暂时无法生成，保留最近结果：模型超时')).toBeTruthy()
      expect(screen.getByTestId('sidebar-suggestion-item-0')).toBeTruthy()
      expect(screen.getByText('先帮您核对订单和退款条件。')).toBeTruthy()
    })
  })

  it('shows explicit sidebar failure state when the initial snapshot load fails', async () => {
    const alpha = buildConversation({ conversationKey: 'alpha', title: 'Alpha', serviceMode: 'manual' })
    fetchConversationsMock.mockResolvedValue(buildPage([alpha]))
    fetchMessagesMock.mockResolvedValue({ items: [], hasMore: false })
    fetchSidebarSnapshotMock.mockRejectedValueOnce(new Error('sidebar api down'))

    render(<MessageManagementView />)

    await waitFor(() => {
      expect(screen.getAllByText('侧边栏加载失败，可点击“刷新洞察”重试：sidebar api down').length).toBeGreaterThanOrEqual(1)
      expect(screen.getByTestId('message-management-sidebar').getAttribute('data-sidebar-loaded')).toBe('false')
      expect(screen.getByTestId('message-management-sidebar').getAttribute('data-sidebar-stale')).toBe('true')
      expect(screen.getAllByText('生成失败')).toHaveLength(2)
      expect(screen.getByTestId('sidebar-refresh-insight').hasAttribute('disabled')).toBe(false)
    })
  })

  it('sends sidebar refresh commands and applies the returned snapshot', async () => {
    const alpha = buildConversation({ conversationKey: 'alpha', title: 'Alpha', serviceMode: 'manual' })
    fetchConversationsMock.mockResolvedValue(buildPage([alpha]))
    fetchMessagesMock.mockResolvedValue({ items: [], hasMore: false })
    fetchSidebarSnapshotMock.mockResolvedValue(buildSidebarSnapshot({
      conversationKey: 'alpha',
      claimState: 'claimed',
      insightState: 'ready',
      insightPayload: '{"summary":"旧洞察","riskFlags":[],"reasonQuotes":[]}',
      suggestionState: 'ready',
      suggestionPayload: '[{"text":"旧建议","toneLabel":"旧","useWhen":"旧场景","notFor":"旧限制"}]',
    }))
    refreshSidebarInsightMock.mockResolvedValueOnce(buildSidebarSnapshot({
      conversationKey: 'alpha',
      claimState: 'claimed',
      insightState: 'ready',
      insightPayload: '{"summary":"新洞察结果","riskFlags":[],"reasonQuotes":[]}',
      suggestionState: 'ready',
      suggestionPayload: '[{"text":"旧建议","toneLabel":"旧","useWhen":"旧场景","notFor":"旧限制"}]',
    }))
    refreshSidebarSuggestionsMock.mockResolvedValueOnce(buildSidebarSnapshot({
      conversationKey: 'alpha',
      claimState: 'claimed',
      insightState: 'ready',
      insightPayload: '{"summary":"新洞察结果","riskFlags":[],"reasonQuotes":[]}',
      suggestionState: 'ready',
      suggestionPayload: '[{"text":"新建议结果","toneLabel":"安抚","useWhen":"客户催发货","notFor":"客户要退款"}]',
    }))

    render(<MessageManagementView />)

    await waitFor(() => {
      expect(screen.getByText('旧洞察')).toBeTruthy()
      expect(screen.getByText('旧建议')).toBeTruthy()
    })

    fireEvent.click(screen.getByTestId('sidebar-refresh-insight'))

    await waitFor(() => {
      expect(refreshSidebarInsightMock).toHaveBeenCalledWith('alpha')
      expect(screen.getByText('新洞察结果')).toBeTruthy()
    })

    fireEvent.click(screen.getByTestId('sidebar-refresh-suggestions'))

    await waitFor(() => {
      expect(refreshSidebarSuggestionsMock).toHaveBeenCalledWith('alpha')
      expect(screen.getByText('新建议结果')).toBeTruthy()
    })
  })

  it('caches sidebar snapshots per conversation and refetches once for active invalidation plus ready events', async () => {
    const alpha = buildConversation({ conversationKey: 'alpha', title: 'Alpha', lastMessageAt: 1713169000000 })
    const beta = buildConversation({ conversationKey: 'beta', title: 'Beta', lastMessageAt: 1713168000000 })
    fetchConversationsMock.mockResolvedValue(buildPage([alpha, beta]))
    fetchMessagesMock.mockResolvedValue({ items: [], hasMore: false })
    fetchSidebarSnapshotMock
      .mockResolvedValueOnce(buildSidebarSnapshot({
        conversationKey: 'alpha',
        insightRevisionKey: 'insight-alpha-v1',
        suggestionRevisionKey: 'suggest-alpha-v1',
        generatedAt: 1711612810000,
      }))
      .mockResolvedValueOnce(buildSidebarSnapshot({
        conversationKey: 'alpha',
        insightRevisionKey: 'insight-alpha-v2',
        suggestionRevisionKey: 'suggest-alpha-v2',
        generatedAt: 1711612820000,
      }))
      .mockResolvedValueOnce(buildSidebarSnapshot({
        conversationKey: 'beta',
        insightRevisionKey: 'insight-beta-v1',
        suggestionRevisionKey: 'suggest-beta-v1',
        generatedAt: 1711612830000,
      }))

    render(<MessageManagementView />)

    await waitFor(() => {
      expect(fetchSidebarSnapshotMock).toHaveBeenCalledTimes(1)
      expect(fetchSidebarSnapshotMock).toHaveBeenNthCalledWith(1, 'alpha')
      expect(screen.getByTestId('message-management-sidebar').getAttribute('data-sidebar-revision')).toBe('insight-alpha-v1::suggest-alpha-v1::1711612810000')
    })

    emitInboxEvent(buildSidebarEvent('sidebar_invalidated', {
      conversationKey: 'alpha',
      insightStatus: 'stale',
      suggestionStatus: 'hidden',
      insightRevisionKey: 'insight-alpha-v2',
      suggestionRevisionKey: 'suggest-alpha-v2',
      generatedAt: 1711612820000,
    }))
    emitInboxEvent(buildSidebarEvent('sidebar_invalidated', {
      conversationKey: 'alpha',
      insightStatus: 'stale',
      suggestionStatus: 'hidden',
      insightRevisionKey: 'insight-alpha-v2',
      suggestionRevisionKey: 'suggest-alpha-v2',
      generatedAt: 1711612820000,
    }))

    await waitFor(() => {
      expect(screen.getByTestId('message-management-sidebar').getAttribute('data-sidebar-stale')).toBe('true')
    })

    emitInboxEvent(buildSidebarEvent('sidebar_ready', {
      conversationKey: 'alpha',
      insightStatus: 'ready',
      suggestionStatus: 'hidden',
      insightRevisionKey: 'insight-alpha-v2',
      suggestionRevisionKey: 'suggest-alpha-v2',
      generatedAt: 1711612820000,
    }))

    await waitFor(() => {
      expect(fetchSidebarSnapshotMock).toHaveBeenCalledTimes(2)
      expect(fetchSidebarSnapshotMock).toHaveBeenNthCalledWith(2, 'alpha')
      expect(screen.getByTestId('message-management-sidebar').getAttribute('data-sidebar-revision')).toBe('insight-alpha-v2::suggest-alpha-v2::1711612820000')
      expect(screen.getByTestId('message-management-sidebar').getAttribute('data-sidebar-stale')).toBe('false')
    })

    await new Promise((resolve) => {
      globalThis.setTimeout(resolve, 500)
    })

    expect(fetchSidebarSnapshotMock).toHaveBeenCalledTimes(2)

    fireEvent.click(screen.getByTestId('conversation-row-beta'))

    await waitFor(() => {
      expect(screen.getByRole('heading', { name: 'Beta' })).toBeTruthy()
      expect(fetchSidebarSnapshotMock).toHaveBeenCalledTimes(3)
      expect(fetchSidebarSnapshotMock).toHaveBeenNthCalledWith(3, 'beta')
    })

    fireEvent.click(screen.getByTestId('conversation-row-alpha'))

    await waitFor(() => {
      expect(screen.getByRole('heading', { name: 'Alpha' })).toBeTruthy()
    })

    expect(fetchSidebarSnapshotMock).toHaveBeenCalledTimes(3)
  })

  it('refetches the active sidebar snapshot once when a sidebar_failed event arrives with a newer revision', async () => {
    const alpha = buildConversation({ conversationKey: 'alpha', title: 'Alpha' })
    fetchConversationsMock.mockResolvedValue(buildPage([alpha]))
    fetchMessagesMock.mockResolvedValue({ items: [], hasMore: false })
    fetchSidebarSnapshotMock
      .mockResolvedValueOnce(buildSidebarSnapshot({
        conversationKey: 'alpha',
        insightRevisionKey: 'insight-alpha-v1',
        suggestionRevisionKey: 'suggest-alpha-v1',
        generatedAt: 1711612810000,
      }))
      .mockResolvedValueOnce(buildSidebarSnapshot({
        conversationKey: 'alpha',
        insightState: 'failed',
        suggestionState: 'hidden',
        insightRevisionKey: 'insight-alpha-v2',
        suggestionRevisionKey: 'suggest-alpha-v2',
        generatedAt: 1711612840000,
      }))

    render(<MessageManagementView />)

    await waitFor(() => {
      expect(fetchSidebarSnapshotMock).toHaveBeenCalledTimes(1)
      expect(screen.getByTestId('message-management-sidebar').getAttribute('data-sidebar-revision')).toBe('insight-alpha-v1::suggest-alpha-v1::1711612810000')
    })

    emitInboxEvent(buildSidebarEvent('sidebar_failed', {
      conversationKey: 'alpha',
      insightStatus: 'failed',
      suggestionStatus: 'hidden',
      insightRevisionKey: 'insight-alpha-v2',
      suggestionRevisionKey: 'suggest-alpha-v2',
      generatedAt: 1711612840000,
    }))

    await waitFor(() => {
      expect(fetchSidebarSnapshotMock).toHaveBeenCalledTimes(2)
      expect(fetchSidebarSnapshotMock).toHaveBeenNthCalledWith(2, 'alpha')
      expect(screen.getByTestId('message-management-sidebar').getAttribute('data-sidebar-revision')).toBe('insight-alpha-v2::suggest-alpha-v2::1711612840000')
    })
  })

  it('surfaces websocket timeout failures with retry feedback instead of hanging on loading', async () => {
    connectInboxRealtimeMock.mockRejectedValue(new Error('WebSocket 响应超时，请重试'))

    render(<MessageManagementView />)

    await waitFor(() => {
      expect(screen.getByText('WebSocket 响应超时，请重试')).toBeTruthy()
      expect(screen.getByRole('button', { name: '重试' })).toBeTruthy()
    })

    expect(screen.queryByText('加载会话中...')).toBeNull()
    expect(fetchConversationsMock).not.toHaveBeenCalled()
  })

  it('requests a fresh websocket snapshot when switching tabs', async () => {
    const alpha = buildConversation({ conversationKey: 'alpha', title: 'Alpha', serviceMode: 'ai' })
    const beta = buildConversation({ conversationKey: 'beta', title: 'Beta', serviceMode: 'manual' })
    fetchConversationsMock
      .mockResolvedValueOnce(buildPage([alpha]))
      .mockResolvedValueOnce(buildPage([beta]))

    render(<MessageManagementView />)

    await waitFor(() => {
      expect(screen.getByTestId('conversation-row-alpha')).toBeTruthy()
    })

    fireEvent.click(screen.getByRole('button', { name: '转人工' }))

    await waitFor(() => {
      expect(fetchConversationsMock).toHaveBeenNthCalledWith(2, { filter: 'manual' })
      expect(screen.getByTestId('conversation-row-beta')).toBeTruthy()
    })
  })

  it('updates the visible thread and list from websocket events after send without manual refresh', async () => {
    const alpha = buildConversation({ conversationKey: 'alpha', title: 'Alpha', serviceMode: 'manual' })
    fetchConversationsMock.mockResolvedValue(buildPage([alpha]))
    fetchMessagesMock.mockResolvedValue({ items: [], hasMore: false })
    sendMessageMock.mockResolvedValue(buildSendAttempt({ conversationKey: 'alpha', idempotencyKey: 'req-send' }))

    render(<MessageManagementView />)

    await waitFor(() => {
      expect(screen.getByPlaceholderText('输入消息后点击发送')).toBeTruthy()
    })

    fireEvent.change(screen.getByPlaceholderText('输入消息后点击发送'), { target: { value: '现在真的发送' } })
    fireEvent.click(screen.getByRole('button', { name: '发送消息' }))

    await waitFor(() => {
      expect(sendMessageMock).toHaveBeenCalledTimes(1)
      expect(sendMessageMock.mock.calls[0][0]).toBe('alpha')
      expect(sendMessageMock.mock.calls[0][1]).toMatchObject({ text: '现在真的发送' })
      expect(screen.getByText('消息发送成功')).toBeTruthy()
      expect((screen.getByPlaceholderText('输入消息后点击发送') as HTMLTextAreaElement).value).toBe('')
    })

    expect(fetchConversationsMock).toHaveBeenCalledTimes(1)
    expect(fetchMessagesMock).toHaveBeenCalledTimes(1)

    emitInboxEvent({
      type: 'event',
      eventType: 'message_created',
      cursor: '100',
      timestamp: Date.now(),
      payload: {
        conversationKey: 'alpha',
        messageId: 'msg-new',
        message: buildMessage({
          id: 'msg-new',
          conversationKey: 'alpha',
          senderRole: 'AGENT',
          senderName: '客服A',
          direction: 'OUTBOUND',
          textContent: '现在真的发送',
          occurredAt: 1713169000000,
        }),
      },
    })
    emitInboxEvent({
      type: 'event',
      eventType: 'conversation_updated',
      cursor: '101',
      timestamp: Date.now(),
      payload: {
        conversationKey: 'alpha',
        conversation: {
          ...alpha,
          serviceMode: 'MANUAL',
          lastMessagePreview: '现在真的发送',
          lastMessageAt: 1713169000000,
        },
      },
    })

    await waitFor(() => {
      expect(screen.getByTestId('timeline-message-msg-new')).toBeTruthy()
      expect(within(screen.getByTestId('conversation-row-alpha')).getByText('现在真的发送')).toBeTruthy()
    })

    expect(fetchConversationsMock).toHaveBeenCalledTimes(1)
    expect(fetchMessagesMock).toHaveBeenCalledTimes(1)
  })

  it('turns the same transient outbound item into failed state when send fails', async () => {
    const alpha = buildConversation({ conversationKey: 'alpha', title: 'Alpha', serviceMode: 'manual' })
    const localDraftId = 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaa1'
    const attemptRequestId = 'bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbb1'
    fetchConversationsMock.mockResolvedValue(buildPage([alpha]))
    sendMessageMock.mockRejectedValue(new Error('发送失败：渠道暂不可用'))

    const randomUuidSpy = vi.spyOn(crypto, 'randomUUID')
      .mockReturnValueOnce(localDraftId)
      .mockReturnValueOnce(attemptRequestId)

    render(<MessageManagementView />)

    await waitFor(() => {
      expect(screen.getByPlaceholderText('输入消息后点击发送')).toBeTruthy()
    })

    const textarea = screen.getByPlaceholderText('输入消息后点击发送') as HTMLTextAreaElement
    fireEvent.change(textarea, { target: { value: '失败时保留输入' } })
    fireEvent.click(screen.getByRole('button', { name: '发送消息' }))

    await waitFor(() => {
      expect(sendMessageMock).toHaveBeenCalledWith('alpha', {
        text: '失败时保留输入',
        clientRequestId: attemptRequestId,
      })
      expectTransientSendState(localDraftId, 'failed')
      expect(screen.getByRole('button', { name: '重试发送 失败时保留输入' })).toBeTruthy()
      expect(screen.getByText('发送失败：渠道暂不可用')).toBeTruthy()
      expect(textarea.value).toBe('')
    })

    randomUuidSpy.mockRestore()
  })

  it('treats LOCAL_PERSIST_FAILED as a blocking non-retryable failure', async () => {
    const alpha = buildConversation({ conversationKey: 'alpha', title: 'Alpha', serviceMode: 'manual' })
    const localDraftId = 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaa8'
    const attemptRequestId = 'cccccccc-cccc-4ccc-8ccc-ccccccccccc1'
    fetchConversationsMock.mockResolvedValue(buildPage([alpha]))
    sendMessageMock.mockRejectedValue(buildAckFailure('发送失败：本地持久化异常', 'LOCAL_PERSIST_FAILED'))

    const randomUuidSpy = vi.spyOn(crypto, 'randomUUID')
      .mockReturnValueOnce(localDraftId)
      .mockReturnValueOnce(attemptRequestId)

    render(<MessageManagementView />)

    await waitFor(() => {
      expect(screen.getByPlaceholderText('输入消息后点击发送')).toBeTruthy()
    })

    fireEvent.change(screen.getByPlaceholderText('输入消息后点击发送'), { target: { value: '这条消息可能已外发' } })
    fireEvent.click(screen.getByRole('button', { name: '发送消息' }))

    await waitFor(() => {
      expect(sendMessageMock).toHaveBeenCalledWith('alpha', {
        text: '这条消息可能已外发',
        clientRequestId: attemptRequestId,
      })
      expectTransientSendState(localDraftId, 'failed')
      expect(screen.getByTestId(`transient-message-blocking-${localDraftId}`)).toBeTruthy()
      expect(screen.queryByRole('button', { name: '重试发送 这条消息可能已外发' })).toBeNull()
      expect(screen.getByText('发送失败：本地持久化异常。消息可能已外发，请勿重试，请联系技术支持处理。')).toBeTruthy()
    })

    randomUuidSpy.mockRestore()
  })

  it('keeps the ack success result when a later websocket failure arrives', async () => {
    const alpha = buildConversation({ conversationKey: 'alpha', title: 'Alpha', serviceMode: 'manual' })
    const localDraftId = 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaa2'
    const attemptRequestId = '11111111-1111-4111-8111-111111111111'
    fetchConversationsMock.mockResolvedValue(buildPage([alpha]))
    sendMessageMock.mockResolvedValue(buildSendAttempt({ conversationKey: 'alpha', idempotencyKey: attemptRequestId }))

    const randomUuidSpy = vi.spyOn(crypto, 'randomUUID')
      .mockReturnValueOnce(localDraftId)
      .mockReturnValueOnce(attemptRequestId)

    render(<MessageManagementView />)

    await waitFor(() => {
      expect(screen.getByPlaceholderText('输入消息后点击发送')).toBeTruthy()
    })

    const textarea = screen.getByPlaceholderText('输入消息后点击发送') as HTMLTextAreaElement
    fireEvent.change(textarea, { target: { value: '需要被恢复的草稿' } })
    fireEvent.click(screen.getByRole('button', { name: '发送消息' }))

    await waitFor(() => {
      expect(sendMessageMock).toHaveBeenCalledWith('alpha', {
        text: '需要被恢复的草稿',
        clientRequestId: attemptRequestId,
      })
      expect(textarea.value).toBe('')
      expect(screen.getByText('消息发送成功')).toBeTruthy()
      expectTransientSendState(localDraftId, 'sent')
    })

    emitInboxEvent({
      type: 'event',
      eventType: 'message_send_status_changed',
      cursor: '102',
      timestamp: Date.now(),
      payload: {
        conversationKey: 'alpha',
        attemptId: 'attempt-1',
        messageId: null,
        attempt: buildSendAttempt({
          conversationKey: 'alpha',
          idempotencyKey: attemptRequestId,
          status: 'FAILED',
          failureCode: 'DELIVERY_FAILED',
          failureMessage: '渠道最终发送失败',
          chatMessageId: 'chat-msg-1',
        }),
      },
    })

    expectTransientSendState(localDraftId, 'sent')
    expect(screen.queryByRole('button', { name: '重试发送 需要被恢复的草稿' })).toBeNull()
    expect(screen.queryByText('渠道最终发送失败')).toBeNull()
    expect(textarea.value).toBe('')
    expect(screen.getByText('消息发送成功')).toBeTruthy()

    randomUuidSpy.mockRestore()
  })

  describe('future transient outbound item contract', () => {
    it('renders a local sending item immediately and then turns that same item into failed state with inline retry affordance', async () => {
      const alpha = buildConversation({ conversationKey: 'alpha', title: 'Alpha', serviceMode: 'manual' })
      const localDraftId = 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaa3'
      const attemptRequestId = '11111111-1111-4111-8111-111111111111'
      const sendDeferred = createDeferred<InboxSendAttempt>()
      fetchConversationsMock.mockResolvedValue(buildPage([alpha]))
      sendMessageMock.mockReturnValue(sendDeferred.promise)

      const randomUuidSpy = vi.spyOn(crypto, 'randomUUID')
        .mockReturnValueOnce(localDraftId)
        .mockReturnValueOnce(attemptRequestId)

      render(<MessageManagementView />)

      await waitFor(() => {
        expect(screen.getByPlaceholderText('输入消息后点击发送')).toBeTruthy()
      })

      fireEvent.change(screen.getByPlaceholderText('输入消息后点击发送'), { target: { value: '未来态发送中消息' } })
      fireEvent.click(screen.getByRole('button', { name: '发送消息' }))

      await waitFor(() => {
        expect(sendMessageMock).toHaveBeenCalledWith('alpha', {
          text: '未来态发送中消息',
          clientRequestId: attemptRequestId,
        })
      })

      expectTransientSendState(localDraftId, 'sending')
      expect(screen.getByText('未来态发送中消息')).toBeTruthy()

      sendDeferred.reject(new Error('发送失败：渠道暂不可用'))

      await waitFor(() => {
        expectTransientSendState(localDraftId, 'failed')
        expect(screen.getByRole('button', { name: '重试发送 未来态发送中消息' })).toBeTruthy()
      })

      randomUuidSpy.mockRestore()
    })

    it('does not let websocket send-status events finalize the originator before ack resolves', async () => {
      const alpha = buildConversation({ conversationKey: 'alpha', title: 'Alpha', serviceMode: 'manual' })
      const localDraftId = 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaa7'
      const attemptRequestId = '44444444-4444-4444-8444-444444444444'
      const sendDeferred = createDeferred<InboxSendAttempt>()
      fetchConversationsMock.mockResolvedValue(buildPage([alpha]))
      sendMessageMock.mockReturnValue(sendDeferred.promise)

      const randomUuidSpy = vi.spyOn(crypto, 'randomUUID')
        .mockReturnValueOnce(localDraftId)
        .mockReturnValueOnce(attemptRequestId)

      render(<MessageManagementView />)

      await waitFor(() => {
        expect(screen.getByPlaceholderText('输入消息后点击发送')).toBeTruthy()
      })

      fireEvent.change(screen.getByPlaceholderText('输入消息后点击发送'), { target: { value: 'ack 之前不应被事件终态化' } })
      fireEvent.click(screen.getByRole('button', { name: '发送消息' }))

      await waitFor(() => {
        expect(sendMessageMock).toHaveBeenCalledWith('alpha', {
          text: 'ack 之前不应被事件终态化',
          clientRequestId: attemptRequestId,
        })
      })

      emitInboxEvent({
        type: 'event',
        eventType: 'message_send_status_changed',
        cursor: '102.5',
        timestamp: Date.now(),
        payload: {
          conversationKey: 'alpha',
          attemptId: 'attempt-1',
          messageId: null,
          attempt: buildSendAttempt({
            conversationKey: 'alpha',
            idempotencyKey: attemptRequestId,
            status: 'FAILED',
            failureCode: 'DELIVERY_FAILED',
            failureMessage: '这条事件不应抢先完成 originator',
            chatMessageId: null,
          }),
        },
      })

      expectTransientSendState(localDraftId, 'sending')
      expect(screen.queryByText('这条事件不应抢先完成 originator')).toBeNull()

      sendDeferred.resolve(buildSendAttempt({ conversationKey: 'alpha', idempotencyKey: attemptRequestId, status: 'SENT' }))

      await waitFor(() => {
        expectTransientSendState(localDraftId, 'sent')
        expect(screen.getByText('消息发送成功')).toBeTruthy()
      })

      randomUuidSpy.mockRestore()
    })

    it('retries a failed transient item with the frozen original payload instead of the latest draft value', async () => {
      const alpha = buildConversation({ conversationKey: 'alpha', title: 'Alpha', serviceMode: 'manual' })
      const localDraftId = 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaa4'
      const firstRequestId = '11111111-1111-4111-8111-111111111111'
      const retryRequestId = '22222222-2222-4222-8222-222222222222'
      fetchConversationsMock.mockResolvedValue(buildPage([alpha]))
      sendMessageMock
        .mockRejectedValueOnce(new Error('发送失败：渠道暂不可用'))
        .mockResolvedValueOnce(buildSendAttempt({ conversationKey: 'alpha', idempotencyKey: retryRequestId }))

      const randomUuidSpy = vi.spyOn(crypto, 'randomUUID')
        .mockReturnValueOnce(localDraftId)
        .mockReturnValueOnce(firstRequestId)
        .mockReturnValueOnce(retryRequestId)

      render(<MessageManagementView />)

      await waitFor(() => {
        expect(screen.getByPlaceholderText('输入消息后点击发送')).toBeTruthy()
      })

      const textarea = screen.getByPlaceholderText('输入消息后点击发送') as HTMLTextAreaElement
      fireEvent.change(textarea, { target: { value: '冻结原始内容' } })
      fireEvent.click(screen.getByRole('button', { name: '发送消息' }))

      await waitFor(() => {
        expectTransientSendState(localDraftId, 'failed')
      })

      fireEvent.change(textarea, { target: { value: '后来改过的输入框内容' } })
      fireEvent.click(screen.getByRole('button', { name: '重试发送 冻结原始内容' }))

      await waitFor(() => {
        expect(sendMessageMock).toHaveBeenNthCalledWith(2, 'alpha', {
          text: '冻结原始内容',
          clientRequestId: retryRequestId,
        })
      })

      expect(textarea.value).toBe('后来改过的输入框内容')
      randomUuidSpy.mockRestore()
    })

    it('keeps concurrent transient sends isolated and ignores stale websocket failure from an older attempt', async () => {
      const alpha = buildConversation({ conversationKey: 'alpha', title: 'Alpha', serviceMode: 'manual' })
      const firstLocalDraftId = 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaa5'
      const firstRequestId = '11111111-1111-4111-8111-111111111111'
      const secondLocalDraftId = 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaa6'
      const secondRequestId = '22222222-2222-4222-8222-222222222222'
      const retryRequestId = '33333333-3333-4333-8333-333333333333'
      const firstDeferred = createDeferred<InboxSendAttempt>()
      const secondDeferred = createDeferred<InboxSendAttempt>()
      fetchConversationsMock.mockResolvedValue(buildPage([alpha]))
      sendMessageMock
        .mockReturnValueOnce(firstDeferred.promise)
        .mockReturnValueOnce(secondDeferred.promise)
        .mockResolvedValueOnce(buildSendAttempt({ conversationKey: 'alpha', idempotencyKey: retryRequestId }))

      const randomUuidSpy = vi.spyOn(crypto, 'randomUUID')
        .mockReturnValueOnce(firstLocalDraftId)
        .mockReturnValueOnce(firstRequestId)
        .mockReturnValueOnce(secondLocalDraftId)
        .mockReturnValueOnce(secondRequestId)
        .mockReturnValueOnce(retryRequestId)

      render(<MessageManagementView />)

      await waitFor(() => {
        expect(screen.getByPlaceholderText('输入消息后点击发送')).toBeTruthy()
      })

      const textarea = screen.getByPlaceholderText('输入消息后点击发送') as HTMLTextAreaElement
      fireEvent.change(textarea, { target: { value: '第一条消息' } })
      fireEvent.click(screen.getByRole('button', { name: '发送消息' }))

      fireEvent.change(textarea, { target: { value: '第二条消息' } })
      fireEvent.click(screen.getByRole('button', { name: '发送消息' }))

      await waitFor(() => {
        expectTransientSendState(firstLocalDraftId, 'sending')
        expectTransientSendState(secondLocalDraftId, 'sending')
      })

      secondDeferred.resolve(buildSendAttempt({ conversationKey: 'alpha', idempotencyKey: secondRequestId, status: 'SENT' }))
      firstDeferred.reject(new Error('发送失败：渠道暂不可用'))

      await waitFor(() => {
        expectTransientSendState(firstLocalDraftId, 'failed')
        expectTransientSendState(secondLocalDraftId, 'sent')
      })

      fireEvent.click(screen.getByRole('button', { name: '重试发送 第一条消息' }))

      await waitFor(() => {
        expect(sendMessageMock).toHaveBeenNthCalledWith(3, 'alpha', {
          text: '第一条消息',
          clientRequestId: retryRequestId,
        })
        expectTransientSendState(firstLocalDraftId, 'sent')
      })

      emitInboxEvent({
        type: 'event',
        eventType: 'message_send_status_changed',
        cursor: '103',
        timestamp: Date.now(),
        payload: {
          conversationKey: 'alpha',
          attemptId: 'attempt-old',
          messageId: null,
          attempt: buildSendAttempt({
            conversationKey: 'alpha',
            idempotencyKey: firstRequestId,
            status: 'FAILED',
            failureCode: 'DELIVERY_FAILED',
            failureMessage: '旧尝试失败不应覆盖重试结果',
            chatMessageId: null,
          }),
        },
      })

      expectTransientSendState(firstLocalDraftId, 'sent')
      randomUuidSpy.mockRestore()
    })
  })

  it('marks a selected conversation as read and keeps selection without list refetch', async () => {
    const alpha = buildConversation({ conversationKey: 'alpha', title: 'Alpha', unreadCount: 0, lastMessageAt: 1713169000000 })
    const beta = buildConversation({ conversationKey: 'beta', title: 'Beta', unreadCount: 3, lastMessageAt: 1713168000000 })
    fetchConversationsMock.mockResolvedValue(buildPage([alpha, beta]))
    fetchMessagesMock
      .mockResolvedValueOnce({ items: [], hasMore: false })
      .mockResolvedValueOnce({ items: [buildMessage({ id: 'beta-msg', conversationKey: 'beta', textContent: 'Beta 时间线' })], hasMore: false })
    markAsReadMock.mockResolvedValue({ ...beta, unreadCount: 0 })

    render(<MessageManagementView />)

    await waitFor(() => {
      expect(within(screen.getByTestId('conversation-row-beta')).getByText('3')).toBeTruthy()
    })

    scrollIntoViewMock.mockClear()

    fireEvent.click(screen.getByTestId('conversation-row-beta'))

    await waitFor(() => {
      expect(markAsReadMock).toHaveBeenCalledWith('beta')
      expect(fetchMessagesMock).toHaveBeenNthCalledWith(2, 'beta')
      expect(screen.getByRole('heading', { name: 'Beta' })).toBeTruthy()
      expect(screen.getByText('Beta 时间线')).toBeTruthy()
    })

    expect(scrollIntoViewMock).toHaveBeenCalled()
    expect(fetchConversationsMock).toHaveBeenCalledTimes(1)
    expect(within(screen.getByTestId('conversation-row-beta')).queryByText('3')).toBeNull()
  })

  it('reorders the list from ack truth after pin succeeds without refetching conversations', async () => {
    const alpha = buildConversation({ conversationKey: 'alpha', title: 'Alpha', lastMessageAt: 1713168000000, pinned: false })
    const beta = buildConversation({ conversationKey: 'beta', title: 'Beta', lastMessageAt: 1713169000000, pinned: false })
    fetchConversationsMock.mockResolvedValue(buildPage([alpha, beta]))
    pinConversationMock.mockResolvedValue({ ...alpha, pinned: true, lastMessageAt: 1713170000000 })

    render(<MessageManagementView />)

    await waitFor(() => {
      expect(screen.getByTestId('conversation-row-alpha')).toBeTruthy()
      expect(screen.getByTestId('conversation-row-beta')).toBeTruthy()
    })

    fireEvent.click(screen.getByRole('button', { name: '置顶 Alpha' }))

    await waitFor(() => {
      expect(pinConversationMock).toHaveBeenCalledWith('alpha', true)
    })

    const rows = Array.from(document.querySelectorAll('[data-testid^="conversation-row-"]'))
    expect(rows.map((row) => row.getAttribute('data-testid'))).toEqual([
      'conversation-row-alpha',
      'conversation-row-beta',
    ])
    expect(fetchConversationsMock).toHaveBeenCalledTimes(1)
  })

  it('shows pin failure feedback and preserves current server-truth UI', async () => {
    const alpha = buildConversation({ conversationKey: 'alpha', title: 'Alpha', pinned: false, lastMessageAt: 1713168000000 })
    const beta = buildConversation({ conversationKey: 'beta', title: 'Beta', pinned: true, lastMessageAt: 1713169000000 })
    fetchConversationsMock.mockResolvedValue(buildPage([alpha, beta]))
    pinConversationMock.mockRejectedValue(new Error('置顶失败：服务端暂不可用'))

    render(<MessageManagementView />)

    await waitFor(() => {
      expect(screen.getByTestId('conversation-row-alpha')).toBeTruthy()
      expect(screen.getByTestId('conversation-row-beta')).toBeTruthy()
    })

    fireEvent.click(screen.getByRole('button', { name: '置顶 Alpha' }))

    await waitFor(() => {
      expect(screen.getByRole('alert').textContent).toContain('置顶失败：服务端暂不可用')
    })

    expect(fetchConversationsMock).toHaveBeenCalledTimes(1)
    expect(screen.getByRole('button', { name: '置顶 Alpha' }).getAttribute('aria-pressed')).toBe('false')
    expect(screen.getByRole('button', { name: '取消置顶 Beta' }).getAttribute('aria-pressed')).toBe('true')
  })

  it('keeps service mode success semantics using ack truth instead of manual refresh', async () => {
    const alpha = buildConversation({ conversationKey: 'alpha', title: 'Alpha', serviceMode: 'ai' })
    const manualAlpha = buildConversation({ conversationKey: 'alpha', title: 'Alpha', serviceMode: 'manual' })
    const releasedAlpha = buildConversation({ conversationKey: 'alpha', title: 'Alpha', serviceMode: 'ai' })
    fetchConversationsMock.mockResolvedValue(buildPage([alpha]))
    takeoverConversationMock.mockResolvedValue(manualAlpha)
    releaseConversationMock.mockResolvedValue(releasedAlpha)

    render(<MessageManagementView />)

    await waitFor(() => {
      expect(screen.getByText('AI 接管中')).toBeTruthy()
    })

    fireEvent.click(screen.getByRole('switch', { name: '切换服务模式' }))

    await waitFor(() => {
      expect(takeoverConversationMock).toHaveBeenCalledWith('alpha')
      expect(screen.getByText('人工接管')).toBeTruthy()
    })

    fireEvent.click(screen.getByRole('switch', { name: '切换服务模式' }))

    await waitFor(() => {
      expect(releaseConversationMock).toHaveBeenCalledWith('alpha')
      expect(screen.getByText('AI 接管中')).toBeTruthy()
    })

    expect(fetchConversationsMock).toHaveBeenCalledTimes(1)
  })

  it('applies inbound websocket events to the active timeline without snapshot reload', async () => {
    const alpha = buildConversation({ conversationKey: 'alpha', title: 'Alpha' })
    fetchConversationsMock.mockResolvedValue(buildPage([alpha]))
    fetchMessagesMock.mockResolvedValue({ items: [], hasMore: false })

    render(<MessageManagementView />)

    await waitFor(() => {
      expect(screen.getByText('暂无消息')).toBeTruthy()
    })

    scrollIntoViewMock.mockClear()

    emitInboxEvent({
      type: 'event',
      eventType: 'conversation_updated',
      cursor: '200',
      timestamp: Date.now(),
      payload: {
        conversationKey: 'alpha',
        conversation: {
          ...alpha,
          serviceMode: 'AI',
          lastMessagePreview: '客户发来一条新消息',
          unreadCount: 1,
          lastMessageAt: 1713169100000,
        },
      },
    })
    emitInboxEvent({
      type: 'event',
      eventType: 'message_created',
      cursor: '201',
      timestamp: Date.now(),
      payload: {
        conversationKey: 'alpha',
        messageId: 'alpha-live',
        message: buildMessage({
          id: 'alpha-live',
          conversationKey: 'alpha',
          senderRole: 'CUSTOMER',
          senderName: '客户',
          textContent: '客户发来一条新消息',
          occurredAt: 1713169100000,
        }),
      },
    })

    await waitFor(() => {
      expect(screen.getByTestId('timeline-message-alpha-live')).toBeTruthy()
      expect(within(screen.getByTestId('conversation-row-alpha')).getByText('客户发来一条新消息')).toBeTruthy()
      expect(within(screen.getByTestId('conversation-row-alpha')).getByText('1')).toBeTruthy()
    })

    expect(scrollIntoViewMock).toHaveBeenCalled()
    expect(fetchConversationsMock).toHaveBeenCalledTimes(1)
    expect(fetchMessagesMock).toHaveBeenCalledTimes(1)
  })

  it('shows reconnect status and restores the selected thread from a fresh snapshot after reconnect', async () => {
    const alpha = buildConversation({ conversationKey: 'alpha', title: 'Alpha', lastMessageAt: 1713169000000 })
    const beta = buildConversation({ conversationKey: 'beta', title: 'Beta', lastMessageAt: 1713168000000 })
    const betaUpdated = buildConversation({ conversationKey: 'beta', title: 'Beta', lastMessageAt: 1713170000000, lastMessagePreview: '重连后的最新消息' })
    const reconnectDeferred = createDeferred<void>()

    fetchConversationsMock
      .mockResolvedValueOnce(buildPage([alpha, beta]))
      .mockResolvedValueOnce(buildPage([betaUpdated, alpha]))
    fetchMessagesMock
      .mockResolvedValueOnce({ items: [buildMessage({ id: 'alpha-msg', conversationKey: 'alpha', textContent: 'Alpha 初始消息' })], hasMore: false })
      .mockResolvedValueOnce({ items: [buildMessage({ id: 'beta-msg-old', conversationKey: 'beta', textContent: 'Beta 初始消息' })], hasMore: false })
      .mockResolvedValueOnce({ items: [buildMessage({ id: 'beta-msg-new', conversationKey: 'beta', textContent: '重连后的最新消息' })], hasMore: false })

    render(<MessageManagementView />)

    await waitFor(() => {
      expect(screen.getByText('Alpha 初始消息')).toBeTruthy()
    })

    fireEvent.click(screen.getByTestId('conversation-row-beta'))

    await waitFor(() => {
      expect(screen.getByRole('heading', { name: 'Beta' })).toBeTruthy()
      expect(screen.getByText('Beta 初始消息')).toBeTruthy()
    })

    connectInboxRealtimeMock.mockImplementationOnce(async () => {
      emitConnectionState('connecting')
      await reconnectDeferred.promise
      emitConnectionState('connected')
    })

    emitConnectionState('disconnected')

    await waitFor(() => {
      expect(screen.getByRole('status').textContent).toContain('实时连接已断开，正在重连...')
    })

    await new Promise((resolve) => {
      globalThis.setTimeout(resolve, 1100)
    })

    await waitFor(() => {
      expect(connectInboxRealtimeMock).toHaveBeenCalledTimes(2)
      expect(screen.getByRole('status').textContent).toContain('实时连接恢复中...')
    })

    reconnectDeferred.resolve()

    await waitFor(() => {
      expect(fetchConversationsMock).toHaveBeenCalledTimes(2)
      expect(fetchMessagesMock).toHaveBeenCalledTimes(3)
      expect(screen.getByRole('heading', { name: 'Beta' })).toBeTruthy()
      expect(screen.getByTestId('timeline-message-beta-msg-new')).toBeTruthy()
      expect(within(screen.getByTestId('conversation-row-beta')).getByText('重连后的最新消息')).toBeTruthy()
    })

    expect(screen.queryByText('实时连接已断开，正在重连...')).toBeNull()
  })
})
