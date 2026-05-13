import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { createInboxWebSocketClient, type WebSocketLike } from './inboxSocketClient'
import type { InboxWebSocketEvent } from '@/types'

const authPayloadMock = vi.hoisted(() => vi.fn())
const clearAuthSessionMock = vi.hoisted(() => vi.fn())

vi.mock('../auth', async () => {
  const actual = await vi.importActual<typeof import('../auth')>('../auth')
  return {
    ...actual,
    getWebSocketAuthPayload: authPayloadMock,
    clearAuthSession: clearAuthSessionMock,
  }
})

class MockWebSocket implements WebSocketLike {
  readyState = 0

  sentMessages: string[] = []

  private openListeners: Array<() => void> = []

  private messageListeners: Array<(event: { data: string }) => void> = []

  private closeListeners: Array<() => void> = []

  private errorListeners: Array<() => void> = []

  constructor(public readonly url: string) {}

  send(data: string) {
    this.sentMessages.push(data)
  }

  close() {
    this.readyState = 3
    this.closeListeners.forEach((listener) => listener())
  }

  addEventListener(type: 'open' | 'message' | 'close' | 'error', listener: (...args: never[]) => void) {
    switch (type) {
      case 'open':
        this.openListeners.push(listener as () => void)
        break
      case 'message':
        this.messageListeners.push(listener as (event: { data: string }) => void)
        break
      case 'close':
        this.closeListeners.push(listener as () => void)
        break
      case 'error':
        this.errorListeners.push(listener as () => void)
        break
    }
  }

  open() {
    this.readyState = 1
    this.openListeners.forEach((listener) => listener())
  }

  emitAck(ack: Record<string, unknown>) {
    this.messageListeners.forEach((listener) => listener({ data: JSON.stringify(ack) }))
  }

  emitEvent(event: Record<string, unknown>) {
    this.messageListeners.forEach((listener) => listener({ data: JSON.stringify(event) }))
  }
}

describe('InboxWebSocketClient', () => {
  const originalLocation = window.location
  const sockets: MockWebSocket[] = []

  async function flushMicrotasks() {
    await Promise.resolve()
    await Promise.resolve()
  }

  beforeEach(() => {
    sockets.length = 0
    authPayloadMock.mockReset()
    clearAuthSessionMock.mockReset()
    authPayloadMock.mockReturnValue({ token: 'token-1' })
    Object.defineProperty(window, 'location', {
      configurable: true,
      value: {
        href: 'http://localhost/',
        pathname: '/',
        search: '',
        hash: '',
        replace: vi.fn(),
      },
    })
  })

  afterEach(() => {
    vi.useRealTimers()
    Object.defineProperty(window, 'location', {
      configurable: true,
      value: originalLocation,
    })
  })

  function createSocket(url: string) {
    const socket = new MockWebSocket(url)
    sockets.push(socket)
    return socket
  }

  it('fails fast when the websocket never opens', async () => {
    vi.useFakeTimers()

    const client = createInboxWebSocketClient({
      createSocket,
      openTimeoutMs: 100,
    })

    const connectPromise = client.connect()
    expect(sockets).toHaveLength(1)

    const connectExpectation = expect(connectPromise).rejects.toThrow('WebSocket 连接超时，请重试')
    await vi.advanceTimersByTimeAsync(100)

    await connectExpectation
    expect(sockets[0].readyState).toBe(3)
  })

  it('fails fast when authenticate ack never arrives', async () => {
    vi.useFakeTimers()

    const client = createInboxWebSocketClient({
      createSocket,
      commandTimeoutMs: 100,
    })

    const connectPromise = client.connect()
    expect(sockets).toHaveLength(1)

    sockets[0].open()
    await flushMicrotasks()

    expect(sockets[0].sentMessages).toHaveLength(1)
    expect(JSON.parse(sockets[0].sentMessages[0]!).type).toBe('authenticate')

    const connectExpectation = expect(connectPromise).rejects.toThrow('WebSocket 响应超时，请重试')
    await vi.advanceTimersByTimeAsync(100)

    await connectExpectation
    expect(sockets[0].readyState).toBe(3)
  })

  it('authenticates first and resolves commands on ack success', async () => {
    const client = createInboxWebSocketClient({
      createSocket,
    })

    const connectPromise = client.connect()
    expect(sockets).toHaveLength(1)
    expect(sockets[0].url).toContain('/api/messages')

    sockets[0].open()
    await vi.waitFor(async () => {
      expect(sockets[0].sentMessages).toHaveLength(1)
    })

    const authCommand = JSON.parse(sockets[0].sentMessages[0]!)
    expect(authCommand.type).toBe('authenticate')
    expect(authCommand.payload).toEqual({ token: 'token-1' })

    sockets[0].emitAck({
      type: 'ack',
      clientCommandId: authCommand.clientCommandId,
      status: 200,
      message: 'ok',
      payload: { user: { id: 'operator-1', username: 'admin', tenantId: 'tenant-a' } },
    })

    await connectPromise

    const requestPromise = client.request('fetch_messages', { conversationKey: 'conversation-1' })
    await vi.waitFor(() => {
      expect(sockets[0].sentMessages).toHaveLength(2)
    })

    const command = JSON.parse(sockets[0].sentMessages[1]!)
    expect(command.type).toBe('fetch_messages')
    expect(command.clientCommandId).not.toBe(command.payload?.idempotencyKey)

    sockets[0].emitAck({
      type: 'ack',
      clientCommandId: command.clientCommandId,
      status: 200,
      message: 'success',
      payload: { items: [], hasMore: false },
    })

    await expect(requestPromise).resolves.toEqual({ items: [], hasMore: false })
  })

  it('rejects command failures and clears auth on auth failure', async () => {
    const client = createInboxWebSocketClient({ createSocket })
    const connectPromise = client.connect()
    sockets[0].open()

    await vi.waitFor(() => {
      expect(sockets[0].sentMessages).toHaveLength(1)
    })

    const authCommand = JSON.parse(sockets[0].sentMessages[0]!)
    sockets[0].emitAck({
      type: 'ack',
      clientCommandId: authCommand.clientCommandId,
      status: 401,
      errorCode: 'AUTH_FAILED',
      message: '登录已失效',
      payload: null,
    })

    await expect(connectPromise).rejects.toThrow('登录状态已失效，请重新登录')
    expect(clearAuthSessionMock).toHaveBeenCalledTimes(1)

    authPayloadMock.mockReturnValue({ token: 'token-1' })
    const retryConnect = client.connect()
    expect(sockets).toHaveLength(2)
    sockets[1].open()
    await vi.waitFor(() => {
      expect(sockets[1].sentMessages).toHaveLength(1)
    })

    const retryAuthCommand = JSON.parse(sockets[1].sentMessages[0]!)
    sockets[1].emitAck({
      type: 'ack',
      clientCommandId: retryAuthCommand.clientCommandId,
      status: 200,
      message: 'ok',
      payload: { user: { id: 'operator-1', username: 'admin', tenantId: 'tenant-a' } },
    })
    await retryConnect

    const requestPromise = client.request('takeover_conversation', { conversationKey: 'conversation-1', reason: 'handoff' })
    await vi.waitFor(() => {
      expect(sockets[1].sentMessages).toHaveLength(2)
    })

    const command = JSON.parse(sockets[1].sentMessages[1]!)
    sockets[1].emitAck({
      type: 'ack',
      clientCommandId: command.clientCommandId,
      status: 409,
      errorCode: 'CONVERSATION_CONFLICT',
      message: '会话状态已变化，请刷新后重试',
      payload: null,
    })

    await expect(requestPromise).rejects.toThrow('会话状态已变化，请刷新后重试')
  })

  it('fails fast when a command ack never arrives after connect', async () => {
    vi.useFakeTimers()

    const client = createInboxWebSocketClient({
      createSocket,
      commandTimeoutMs: 100,
    })

    const connectPromise = client.connect()
    sockets[0].open()
    await flushMicrotasks()

    const authCommand = JSON.parse(sockets[0].sentMessages[0]!)
    sockets[0].emitAck({
      type: 'ack',
      clientCommandId: authCommand.clientCommandId,
      status: 200,
      message: 'ok',
      payload: { user: { id: 'operator-1', username: 'admin', tenantId: 'tenant-a' } },
    })

    await connectPromise

    const requestPromise = client.request('fetch_messages', { conversationKey: 'conversation-1' })
    await flushMicrotasks()

    expect(sockets[0].sentMessages).toHaveLength(2)
    expect(JSON.parse(sockets[0].sentMessages[1]!).type).toBe('fetch_messages')

    const requestExpectation = expect(requestPromise).rejects.toThrow('WebSocket 响应超时，请重试')
    await vi.advanceTimersByTimeAsync(100)

    await requestExpectation
    expect(sockets[0].readyState).toBe(3)

    authPayloadMock.mockReturnValue({ token: 'token-1' })
    const retryPromise = client.request('fetch_messages', { conversationKey: 'conversation-1' })
    expect(sockets).toHaveLength(2)

    sockets[1].open()
    await flushMicrotasks()

    const retryAuthCommand = JSON.parse(sockets[1].sentMessages[0]!)
    sockets[1].emitAck({
      type: 'ack',
      clientCommandId: retryAuthCommand.clientCommandId,
      status: 200,
      message: 'ok',
      payload: { user: { id: 'operator-1', username: 'admin', tenantId: 'tenant-a' } },
    })

    await vi.waitFor(() => {
      expect(sockets[1].sentMessages).toHaveLength(2)
    })

    const retryCommand = JSON.parse(sockets[1].sentMessages[1]!)
    sockets[1].emitAck({
      type: 'ack',
      clientCommandId: retryCommand.clientCommandId,
      status: 200,
      message: 'success',
      payload: { items: [], hasMore: false },
    })

    await expect(retryPromise).resolves.toEqual({ items: [], hasMore: false })
  })

  it('reconnects by re-authenticating and resumes from the last seen cursor before continuing requests', async () => {
    const client = createInboxWebSocketClient({ createSocket })

    const firstConnect = client.connect()
    sockets[0].open()
    await vi.waitFor(() => {
      expect(sockets[0].sentMessages).toHaveLength(1)
    })

    const authCommand = JSON.parse(sockets[0].sentMessages[0]!)
    sockets[0].emitAck({
      type: 'ack',
      clientCommandId: authCommand.clientCommandId,
      status: 200,
      message: 'ok',
      payload: { user: { id: 'operator-1', username: 'admin', tenantId: 'tenant-a' } },
    })
    await firstConnect

    sockets[0].emitEvent({
      type: 'event',
      eventType: 'message_created',
      cursor: '100',
      timestamp: Date.now(),
      payload: { conversationKey: 'conversation-1', messageId: 'msg-100', message: { id: 'msg-100', conversationKey: 'conversation-1' } },
    })

    sockets[0].close()

    const requestPromise = client.request('fetch_conversations', { page: 0, size: 20 })
    await vi.waitFor(() => {
      expect(sockets).toHaveLength(2)
    })

    sockets[1].open()

    await vi.waitFor(() => {
      expect(sockets[1].sentMessages).toHaveLength(1)
    })

    const reconnectAuth = JSON.parse(sockets[1].sentMessages[0]!)
    sockets[1].emitAck({
      type: 'ack',
      clientCommandId: reconnectAuth.clientCommandId,
      status: 200,
      message: 'ok',
      payload: { user: { id: 'operator-1', username: 'admin', tenantId: 'tenant-a' } },
    })

    await vi.waitFor(() => {
      expect(sockets[1].sentMessages).toHaveLength(2)
    })

    const resumeCommand = JSON.parse(sockets[1].sentMessages[1]!)
    expect(resumeCommand.type).toBe('resume')
    expect(resumeCommand.payload).toEqual({ cursor: '100' })

    sockets[1].emitAck({
      type: 'ack',
      clientCommandId: resumeCommand.clientCommandId,
      status: 200,
      message: 'resume success',
      payload: { cursor: '100', replayedCount: 0 },
    })

    await vi.waitFor(() => {
      expect(sockets[1].sentMessages).toHaveLength(3)
    })

    const snapshotCommand = JSON.parse(sockets[1].sentMessages[2]!)
    expect(snapshotCommand.type).toBe('fetch_conversations')

    sockets[1].emitAck({
      type: 'ack',
      clientCommandId: snapshotCommand.clientCommandId,
      status: 200,
      message: 'success',
      payload: { content: [], pageable: { number: 0, size: 20 }, pageNumber: 0, size: 20, totalSize: 0, totalPages: 0, numberOfElements: 0, empty: true },
    })

    await expect(requestPromise).resolves.toMatchObject({ empty: true })
    expect(client.getLastEventCursor()).toBe('100')
  })

  it('falls back to snapshot commands when resume returns RESYNC_REQUIRED', async () => {
    const client = createInboxWebSocketClient({ createSocket })

    const firstConnect = client.connect()
    sockets[0].open()
    await vi.waitFor(() => {
      expect(sockets[0].sentMessages).toHaveLength(1)
    })

    const authCommand = JSON.parse(sockets[0].sentMessages[0]!)
    sockets[0].emitAck({
      type: 'ack',
      clientCommandId: authCommand.clientCommandId,
      status: 200,
      message: 'ok',
      payload: { user: { id: 'operator-1', username: 'admin', tenantId: 'tenant-a' } },
    })
    await firstConnect

    sockets[0].emitEvent({
      type: 'event',
      eventType: 'message_created',
      cursor: '200',
      timestamp: Date.now(),
      payload: { conversationKey: 'conversation-1', messageId: 'msg-200', message: { id: 'msg-200', conversationKey: 'conversation-1' } },
    })
    sockets[0].close()

    const requestPromise = client.request('fetch_conversations', { page: 0, size: 20 })
    await vi.waitFor(() => {
      expect(sockets).toHaveLength(2)
    })

    sockets[1].open()
    await vi.waitFor(() => {
      expect(sockets[1].sentMessages).toHaveLength(1)
    })

    const reconnectAuth = JSON.parse(sockets[1].sentMessages[0]!)
    sockets[1].emitAck({
      type: 'ack',
      clientCommandId: reconnectAuth.clientCommandId,
      status: 200,
      message: 'ok',
      payload: { user: { id: 'operator-1', username: 'admin', tenantId: 'tenant-a' } },
    })

    await vi.waitFor(() => {
      expect(sockets[1].sentMessages).toHaveLength(2)
    })

    const resumeCommand = JSON.parse(sockets[1].sentMessages[1]!)
    sockets[1].emitAck({
      type: 'ack',
      clientCommandId: resumeCommand.clientCommandId,
      status: 409,
      errorCode: 'RESYNC_REQUIRED',
      message: '需要重新同步',
      payload: null,
    })

    await vi.waitFor(() => {
      expect(sockets[1].sentMessages).toHaveLength(3)
    })

    const snapshotCommand = JSON.parse(sockets[1].sentMessages[2]!)
    expect(snapshotCommand.type).toBe('fetch_conversations')

    sockets[1].emitAck({
      type: 'ack',
      clientCommandId: snapshotCommand.clientCommandId,
      status: 200,
      message: 'success',
      payload: { content: [], pageable: { number: 0, size: 20 }, pageNumber: 0, size: 20, totalSize: 0, totalPages: 0, numberOfElements: 0, empty: true },
    })

    await expect(requestPromise).resolves.toMatchObject({ empty: true })
    expect(client.getLastEventCursor()).toBeNull()
  })

  it('ignores duplicate and out-of-order events', async () => {
    const client = createInboxWebSocketClient({ createSocket })
    const received: InboxWebSocketEvent[] = []
    client.onEvent((event) => received.push(event))

    const connectPromise = client.connect()
    sockets[0].open()
    await vi.waitFor(() => {
      expect(sockets[0].sentMessages).toHaveLength(1)
    })

    const authCommand = JSON.parse(sockets[0].sentMessages[0]!)
    sockets[0].emitAck({
      type: 'ack',
      clientCommandId: authCommand.clientCommandId,
      status: 200,
      message: 'ok',
      payload: { user: { id: 'operator-1', username: 'admin', tenantId: 'tenant-a' } },
    })
    await connectPromise

    sockets[0].emitEvent({
      type: 'event',
      eventType: 'message_created',
      cursor: '100',
      timestamp: Date.now(),
      payload: { conversationKey: 'conversation-1', messageId: 'msg-100', message: { id: 'msg-100', conversationKey: 'conversation-1' } },
    })
    sockets[0].emitEvent({
      type: 'event',
      eventType: 'message_created',
      cursor: '099',
      timestamp: Date.now(),
      payload: { conversationKey: 'conversation-1', messageId: 'msg-99', message: { id: 'msg-99', conversationKey: 'conversation-1' } },
    })
    sockets[0].emitEvent({
      type: 'event',
      eventType: 'message_created',
      cursor: '100',
      timestamp: Date.now(),
      payload: { conversationKey: 'conversation-1', messageId: 'msg-dup', message: { id: 'msg-dup', conversationKey: 'conversation-1' } },
    })

    expect(received).toHaveLength(1)
    expect(client.getLastEventCursor()).toBe('100')
  })
})
