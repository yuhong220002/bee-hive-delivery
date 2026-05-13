import { clearAuthSession, getWebSocketAuthPayload } from '../auth'
import { resolveUrl } from './index'
import type {
  InboxWebSocketAck,
  InboxWebSocketAuthenticateAckPayload,
  InboxWebSocketAuthenticatePayload,
  InboxWebSocketCommand,
  InboxWebSocketEvent,
  InboxWebSocketResumeAckPayload,
  InboxWebSocketResumePayload,
} from '@/types'

type WebSocketEventLike = {
  data: string
}

type WebSocketCloseLike = {
  code?: number
  reason?: string
}

export type WebSocketLike = {
  readyState: number
  send(data: string): void
  close(code?: number, reason?: string): void
  addEventListener(type: 'open', listener: () => void): void
  addEventListener(type: 'message', listener: (event: WebSocketEventLike) => void): void
  addEventListener(type: 'close', listener: (event: WebSocketCloseLike) => void): void
  addEventListener(type: 'error', listener: () => void): void
}

export type InboxWebSocketConnectionState = 'idle' | 'connecting' | 'connected' | 'disconnected'

type ClientCommandName = InboxWebSocketCommand['type']

type PendingCommand<TPayload> = {
  commandType: ClientCommandName
  resolve: (payload: TPayload) => void
  reject: (error: Error) => void
  socket: WebSocketLike
  timeoutId: ReturnType<typeof globalThis.setTimeout>
}

type InboxWebSocketClientOptions = {
  endpointPath?: string
  createSocket?: (url: string) => WebSocketLike
  openTimeoutMs?: number
  commandTimeoutMs?: number
}

const AUTH_ERROR_MESSAGE = '登录状态已失效，请重新登录'
const CONNECTION_FAILURE_MESSAGE = 'WebSocket 连接失败'
const OPEN_TIMEOUT_MESSAGE = 'WebSocket 连接超时，请重试'
const COMMAND_TIMEOUT_MESSAGE = 'WebSocket 响应超时，请重试'
const DEFAULT_OPEN_TIMEOUT_MS = 5000
const DEFAULT_COMMAND_TIMEOUT_MS = 5000

function redirectToLogin() {
  if (typeof window === 'undefined') {
    return
  }

  const from = `${window.location.pathname}${window.location.search}${window.location.hash}`
  const target = from && from !== '/login'
    ? `/login?from=${encodeURIComponent(from)}`
    : '/login'
  window.location.replace(target)
}

function toWebSocketUrl(path: string) {
  const resolved = resolveUrl(path)
  if (/^wss?:\/\//i.test(resolved)) {
    return resolved
  }

  const absolute = typeof window === 'undefined'
    ? new URL(resolved, 'http://localhost')
    : new URL(resolved, window.location.href)

  absolute.protocol = absolute.protocol === 'https:' ? 'wss:' : 'ws:'
  return absolute.toString()
}

function isNumericCursor(cursor: string) {
  return /^-?\d+$/.test(cursor)
}

function compareCursor(left: string, right: string) {
  if (isNumericCursor(left) && isNumericCursor(right)) {
    const diff = BigInt(left) - BigInt(right)
    if (diff > 0n) return 1
    if (diff < 0n) return -1
    return 0
  }

  return left.localeCompare(right)
}

function createAckError(ack: InboxWebSocketAck<unknown>) {
  const error = new Error(ack.message || `WebSocket command failed: ${ack.status}`)
  ;(error as Error & { status?: number; errorCode?: string | null; payload?: unknown }).status = ack.status
  ;(error as Error & { status?: number; errorCode?: string | null; payload?: unknown }).errorCode = ack.errorCode ?? null
  ;(error as Error & { status?: number; errorCode?: string | null; payload?: unknown }).payload = ack.payload
  return error
}

export class InboxWebSocketClient {
  private readonly endpointUrl: string

  private readonly createSocket: (url: string) => WebSocketLike

  private readonly openTimeoutMs: number

  private readonly commandTimeoutMs: number

  private socket: WebSocketLike | null = null

  private connectPromise: Promise<void> | null = null

  private authenticatedSessionKey: string | null = null

  private pendingCommands = new Map<string, PendingCommand<unknown>>()

  private eventListeners = new Set<(event: InboxWebSocketEvent) => void>()

  private connectionStateListeners = new Set<(state: InboxWebSocketConnectionState) => void>()

  private connectionState: InboxWebSocketConnectionState = 'idle'

  private lastEventCursor: string | null = null

  private commandSequence = 0

  constructor(options: InboxWebSocketClientOptions = {}) {
    this.endpointUrl = toWebSocketUrl(options.endpointPath ?? '/api/messages')
    this.createSocket = options.createSocket ?? ((url: string) => new WebSocket(url))
    this.openTimeoutMs = options.openTimeoutMs ?? DEFAULT_OPEN_TIMEOUT_MS
    this.commandTimeoutMs = options.commandTimeoutMs ?? DEFAULT_COMMAND_TIMEOUT_MS
  }

  getLastEventCursor() {
    return this.lastEventCursor
  }

  onEvent(listener: (event: InboxWebSocketEvent) => void) {
    this.eventListeners.add(listener)
    return () => {
      this.eventListeners.delete(listener)
    }
  }

  onConnectionState(listener: (state: InboxWebSocketConnectionState) => void) {
    this.connectionStateListeners.add(listener)
    listener(this.connectionState)
    return () => {
      this.connectionStateListeners.delete(listener)
    }
  }

  async connect() {
    await this.ensureConnected()
  }

  async request<TPayload extends Record<string, unknown>, TResponse>(
    commandType: ClientCommandName,
    payload: TPayload,
  ): Promise<TResponse> {
    await this.ensureConnected()
    return this.sendCommand<TResponse>(commandType, payload)
  }

  private async ensureConnected() {
    const authPayload = getWebSocketAuthPayload()
    if (!authPayload) {
      clearAuthSession()
      redirectToLogin()
      throw new Error(AUTH_ERROR_MESSAGE)
    }

    const sessionKey = authPayload.token
    if (
      this.socket
      && this.socket.readyState === 1
      && this.authenticatedSessionKey === sessionKey
    ) {
      return
    }

    if (this.connectPromise) {
      return this.connectPromise
    }

    this.updateConnectionState('connecting')
    this.connectPromise = this.openSocketAndAuthenticate(authPayload, sessionKey)

    try {
      await this.connectPromise
    } finally {
      this.connectPromise = null
    }
  }

  private async openSocketAndAuthenticate(authPayload: InboxWebSocketAuthenticatePayload, sessionKey: string) {
    if (this.socket && this.socket.readyState === 1) {
      this.rejectPendingCommands(new Error('WebSocket 连接已重建'))
      this.socket.close()
    }

    const shouldAttemptResume = this.authenticatedSessionKey === sessionKey && this.lastEventCursor !== null
    const resumeCursor = shouldAttemptResume ? this.lastEventCursor : null

    this.authenticatedSessionKey = null

    const socket = this.createSocket(this.endpointUrl)
    this.socket = socket

    this.bindSocket(socket)
    await this.waitForOpen(socket)

    await this.sendCommandThroughSocket<InboxWebSocketAuthenticatePayload, InboxWebSocketAuthenticateAckPayload>(
      socket,
      'authenticate',
      authPayload,
    )

    this.authenticatedSessionKey = sessionKey
    if (resumeCursor) {
      await this.resumeAfterReconnect(socket, resumeCursor)
    }

    this.updateConnectionState('connected')
  }

  private bindSocket(socket: WebSocketLike) {
    socket.addEventListener('message', (event) => {
      if (this.socket !== socket) {
        return
      }

      this.handleMessage(event.data)
    })

    socket.addEventListener('close', () => {
      if (this.socket !== socket) {
        return
      }

      this.socket = null
      this.updateConnectionState('disconnected')
      this.rejectPendingCommands(new Error('WebSocket 连接已关闭'))
    })

    socket.addEventListener('error', () => {
      if (this.socket !== socket) {
        return
      }

      this.socket = null
      this.updateConnectionState('disconnected')
      this.rejectPendingCommands(new Error('WebSocket 连接发生错误'))
    })
  }

  private updateConnectionState(state: InboxWebSocketConnectionState) {
    if (this.connectionState === state) {
      return
    }

    this.connectionState = state

    for (const listener of this.connectionStateListeners) {
      listener(state)
    }
  }

  private handleMessage(rawMessage: string) {
    let parsed: InboxWebSocketAck<unknown> | InboxWebSocketEvent | null = null
    try {
      parsed = JSON.parse(rawMessage) as InboxWebSocketAck<unknown> | InboxWebSocketEvent
    } catch {
      return
    }

    if (!parsed || typeof parsed !== 'object') {
      return
    }

    if (parsed.type === 'ack') {
      this.handleAck(parsed)
      return
    }

    if (parsed.type === 'event') {
      this.handleEvent(parsed)
    }
  }

  private handleAck(ack: InboxWebSocketAck<unknown>) {
    const pending = this.pendingCommands.get(ack.clientCommandId)
    if (!pending) {
      return
    }

    this.clearPendingCommandTimeout(pending)
    this.pendingCommands.delete(ack.clientCommandId)

    if (ack.status >= 200 && ack.status < 300) {
      pending.resolve(ack.payload)
      return
    }

    if (ack.status === 401 || ack.status === 403) {
      clearAuthSession()
      redirectToLogin()
      pending.reject(new Error(AUTH_ERROR_MESSAGE))
      return
    }

    pending.reject(createAckError(ack))
  }

  private handleEvent(event: InboxWebSocketEvent) {
    if (this.lastEventCursor && compareCursor(event.cursor, this.lastEventCursor) <= 0) {
      return
    }

    this.lastEventCursor = event.cursor

    for (const listener of this.eventListeners) {
      listener(event)
    }
  }

  private async resumeAfterReconnect(socket: WebSocketLike, cursor: string) {
    try {
      await this.sendCommandThroughSocket<InboxWebSocketResumePayload, InboxWebSocketResumeAckPayload>(
        socket,
        'resume',
        { cursor },
      )
    }
    catch (error) {
      const maybeAckError = error as Error & { errorCode?: string | null }
      if (maybeAckError?.errorCode === 'RESYNC_REQUIRED') {
        this.lastEventCursor = null
        return
      }
      throw error
    }
  }

  private async sendCommand<TResponse>(commandType: ClientCommandName, payload: Record<string, unknown>) {
    const socket = this.socket
    if (!socket || socket.readyState !== 1) {
      throw new Error('WebSocket 尚未连接')
    }

    return this.sendCommandThroughSocket<Record<string, unknown>, TResponse>(socket, commandType, payload)
  }

  private async sendCommandThroughSocket<TPayload extends Record<string, unknown>, TResponse>(
    socket: WebSocketLike,
    commandType: ClientCommandName,
    payload: TPayload,
  ) {
    const clientCommandId = this.createClientCommandId()
    const command: InboxWebSocketCommand<TPayload> = {
      type: commandType,
      clientCommandId,
      timestamp: Date.now(),
      payload,
    }

    const promise = new Promise<TResponse>((resolve, reject) => {
      const timeoutId = globalThis.setTimeout(() => {
        const pending = this.pendingCommands.get(clientCommandId)
        if (!pending || pending.socket !== socket) {
          return
        }

        this.pendingCommands.delete(clientCommandId)
        this.clearPendingCommandTimeout(pending)
        const error = new Error(COMMAND_TIMEOUT_MESSAGE)
        pending.reject(error)
        this.failSocket(socket, error)
      }, this.commandTimeoutMs)

      this.pendingCommands.set(clientCommandId, {
        commandType,
        resolve: resolve as (payload: unknown) => void,
        reject,
        socket,
        timeoutId,
      })
    })

    try {
      socket.send(JSON.stringify(command))
    } catch (error) {
      const pending = this.pendingCommands.get(clientCommandId)
      if (pending) {
        this.clearPendingCommandTimeout(pending)
      }
      this.pendingCommands.delete(clientCommandId)
      throw error instanceof Error ? error : new Error('WebSocket 消息发送失败')
    }

    return promise
  }

  private createClientCommandId() {
    this.commandSequence += 1
    return `cmd-${Date.now()}-${this.commandSequence}`
  }

  private async waitForOpen(socket: WebSocketLike) {
    if (socket.readyState === 1) {
      return
    }

    await new Promise<void>((resolve, reject) => {
      let settled = false
      const timeoutId = globalThis.setTimeout(() => {
        if (settled) {
          return
        }

        settled = true
        const error = new Error(OPEN_TIMEOUT_MESSAGE)
        this.failSocket(socket, error)
        reject(error)
      }, this.openTimeoutMs)

      const finish = (callback: () => void) => {
        if (settled) {
          return
        }

        settled = true
        globalThis.clearTimeout(timeoutId)
        callback()
      }

      const handleOpen = () => finish(resolve)
      const handleClose = () => finish(() => reject(new Error(CONNECTION_FAILURE_MESSAGE)))
      const handleError = () => finish(() => reject(new Error(CONNECTION_FAILURE_MESSAGE)))

      socket.addEventListener('open', handleOpen)
      socket.addEventListener('close', handleClose)
      socket.addEventListener('error', handleError)
    })
  }

  private rejectPendingCommands(error: Error) {
    for (const [clientCommandId, pending] of this.pendingCommands) {
      this.clearPendingCommandTimeout(pending)
      pending.reject(error)
      this.pendingCommands.delete(clientCommandId)
    }
  }

  private clearPendingCommandTimeout(pending: PendingCommand<unknown>) {
    globalThis.clearTimeout(pending.timeoutId)
  }

  private failSocket(socket: WebSocketLike, error: Error) {
    if (this.socket !== socket) {
      try {
        socket.close(4000, 'timeout')
      } catch {
        // ignore close failures on stale sockets
      }
      return
    }

    this.socket = null
    this.updateConnectionState('disconnected')
    this.rejectPendingCommands(error)

    try {
      socket.close(4000, 'timeout')
    } catch {
      // ignore close failures on timed-out sockets
    }
  }
}

export function createInboxWebSocketClient(options: InboxWebSocketClientOptions = {}) {
  return new InboxWebSocketClient(options)
}
