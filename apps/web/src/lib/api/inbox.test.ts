import { afterEach, describe, expect, it, vi } from 'vitest'

import {
  fetchConversation,
  fetchConversations,
  fetchMessages,
  markAsRead,
  pinConversation,
  releaseConversation,
  sendMessage,
  takeoverConversation,
} from './inbox'

const requestMock = vi.hoisted(() => vi.fn())

vi.mock('./inboxSocketClient', () => ({
  createInboxWebSocketClient: () => ({
    request: requestMock,
  }),
}))

const conversation = {
  id: 'conv-1',
  conversationKey: 'conversation-1',
  customerKey: 'customer-1',
  chatId: 'chat-1',
  botId: 'bot-1',
  conversationType: 'PRIVATE' as const,
  title: '化测工作群',
  subtitle: '最近摘要',
  avatar: null,
  lastMessageId: 'msg-1',
  lastMessageAt: 1711612800000,
  lastMessagePreview: '你好',
  unreadCount: 3,
  pinned: true,
  serviceMode: 'MANUAL' as const,
  queueType: 'MANUAL_QUEUE' as const,
  assignedAgentId: 'agent-1',
  manualTakeoverUntil: null,
  riskFlagsJson: '["risk"]',
  intentFlagsJson: '["intent"]',
}

const conversationPage = {
  content: [conversation],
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
  totalSize: 1,
  totalPages: 1,
  numberOfElements: 1,
  empty: false,
} as const

const message = {
  id: 'msg-1',
  conversationKey: 'conversation-1',
  direction: 'INBOUND' as const,
  senderRole: 'CUSTOMER' as const,
  senderName: 'Amy谢慧',
  messageType: 'TEXT' as const,
  textContent: '你好',
  structuredContentJson: null,
  mediaJson: null,
  occurredAt: 1711612800000,
  recalled: false,
}

const sendAttempt = {
  attemptId: 'attempt-1',
  conversationKey: 'conversation-1',
  idempotencyKey: 'req-1',
  status: 'SENT' as const,
  providerRequestId: 'provider-1',
  providerMessageId: null,
  chatMessageId: 'chat-msg-1',
  failureCode: null,
  failureMessage: null,
  acceptedAt: 1711612800000,
  sentAt: null,
}

describe('inbox api', () => {
  afterEach(() => {
    requestMock.mockReset()
  })

  it('keeps the current call-site semantics while translating to websocket commands', async () => {
    requestMock
      .mockResolvedValueOnce(conversationPage)
      .mockResolvedValueOnce(conversation)
      .mockResolvedValueOnce({ items: [message], hasMore: false })
      .mockResolvedValueOnce(conversation)
      .mockResolvedValueOnce(conversation)
      .mockResolvedValueOnce(conversation)
      .mockResolvedValueOnce(conversation)
      .mockResolvedValueOnce(sendAttempt)

    const page = await fetchConversations({ filter: 'highRisk', keyword: '  Alice  ', page: 2, size: 10 })
    expect(page.content[0]).toMatchObject({ serviceMode: 'manual' })

    await fetchConversation('conversation-1')
    await fetchMessages('conversation-1')
    await markAsRead('conversation-1')
    await takeoverConversation('conversation-1', { manualTakeoverUntil: 123, reason: 'handoff' })
    await releaseConversation('conversation-1', { reason: 'done' })
    await pinConversation('conversation-1', true, 'keep')
    await sendMessage('conversation-1', { text: 'hello', clientRequestId: 'req-1' })

    expect(requestMock).toHaveBeenNthCalledWith(1, 'fetch_conversations', {
      page: 2,
      size: 10,
      keyword: 'Alice',
      riskFlagged: true,
    })
    expect(requestMock).toHaveBeenNthCalledWith(2, 'fetch_conversation_detail', { conversationKey: 'conversation-1' })
    expect(requestMock).toHaveBeenNthCalledWith(3, 'fetch_messages', { conversationKey: 'conversation-1' })
    expect(requestMock).toHaveBeenNthCalledWith(4, 'mark_read', { conversationKey: 'conversation-1' })
    expect(requestMock).toHaveBeenNthCalledWith(5, 'takeover_conversation', { conversationKey: 'conversation-1', manualTakeoverUntil: 123, reason: 'handoff' })
    expect(requestMock).toHaveBeenNthCalledWith(6, 'release_conversation', { conversationKey: 'conversation-1', reason: 'done' })
    expect(requestMock).toHaveBeenNthCalledWith(7, 'pin_conversation', { conversationKey: 'conversation-1', pinned: true, reason: 'keep' })
    expect(requestMock).toHaveBeenNthCalledWith(8, 'send_message', {
      conversationKey: 'conversation-1',
      text: 'hello',
      idempotencyKey: 'req-1',
    })
  })
})
