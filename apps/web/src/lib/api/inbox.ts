import { createInboxWebSocketClient, type InboxWebSocketConnectionState } from './inboxSocketClient'
import type {
  ChatMessageListResponse,
  ChatMessageItem,
  ChatMessageResponse,
  InboxConversation,
  InboxConversationFilterKey,
  InboxSendAttempt,
  InboxConversationResponse,
  InboxSendAttemptResponse,
  PageResponse,
  InboxWebSocketFetchConversationsPayload,
  InboxWebSocketPinConversationPayload,
  InboxWebSocketStateReasonPayload,
  InboxWebSocketTakeoverConversationPayload,
  InboxWebSocketConversationKeyPayload,
  InboxWebSocketSendMessagePayload,
  InboxWebSocketEvent,
  InboxWebSocketCommandType,
} from '@/types'

const inboxSocketClient = createInboxWebSocketClient()

export type InboxRealtimeConnectionState = InboxWebSocketConnectionState

export async function requestInboxCommand<TPayload extends Record<string, unknown>, TResponse>(
  commandType: InboxWebSocketCommandType,
  payload: TPayload,
): Promise<TResponse> {
  return inboxSocketClient.request<TPayload, TResponse>(commandType, payload)
}

export function connectInboxRealtime() {
  return inboxSocketClient.connect()
}

export function subscribeInboxEvents(listener: (event: InboxWebSocketEvent) => void) {
  return inboxSocketClient.onEvent(listener)
}

export function subscribeInboxConnectionState(listener: (state: InboxRealtimeConnectionState) => void) {
  return inboxSocketClient.onConnectionState(listener)
}

export type FetchConversationsParams = {
  page?: number
  size?: number
  keyword?: string
  filter?: InboxConversationFilterKey
  botId?: string
}

export type TakeoverConversationBody = {
  manualTakeoverUntil?: number
  reason?: string
}

export type ReleaseConversationBody = {
  reason?: string
}

export type SendMessageBody = {
  text: string
  clientRequestId: string
}

function toInboxConversation(item: InboxConversationResponse): InboxConversation {
  return {
    ...item,
    serviceMode: item.serviceMode.toLowerCase() as InboxConversation['serviceMode'],
  }
}

function toChatMessageItem(item: ChatMessageResponse): ChatMessageItem {
  return item
}

function toInboxSendAttempt(item: InboxSendAttemptResponse): InboxSendAttempt {
  return item
}

function buildConversationPayload(params: FetchConversationsParams = {}): InboxWebSocketFetchConversationsPayload {
  return {
    page: params.page ?? 0,
    size: params.size ?? 20,
    ...(params.keyword?.trim() ? { keyword: params.keyword.trim() } : {}),
    ...(params.filter === 'manual' ? { serviceMode: 'MANUAL' as const } : {}),
    ...(params.filter === 'highIntent' ? { intentFlagged: true } : {}),
    ...(params.filter === 'highRisk' ? { riskFlagged: true } : {}),
    ...(params.botId ? { botId: params.botId } : {}),
  }
}

export async function fetchConversations(params: FetchConversationsParams = {}): Promise<PageResponse<InboxConversation>> {
  const data = await requestInboxCommand<InboxWebSocketFetchConversationsPayload, PageResponse<InboxConversationResponse>>(
    'fetch_conversations',
    buildConversationPayload(params),
  )
  return {
    ...data,
    content: Array.isArray(data.content) ? data.content.map(toInboxConversation) : [],
  }
}

export async function fetchConversation(conversationKey: string): Promise<InboxConversation> {
  const data = await requestInboxCommand<InboxWebSocketConversationKeyPayload, InboxConversationResponse>(
    'fetch_conversation_detail',
    { conversationKey },
  )
  return toInboxConversation(data)
}

export async function fetchMessages(conversationKey: string): Promise<{ items: ChatMessageItem[]; hasMore: boolean }> {
  const data = await requestInboxCommand<InboxWebSocketConversationKeyPayload, ChatMessageListResponse>(
    'fetch_messages',
    { conversationKey },
  )
  return {
    items: Array.isArray(data.items) ? data.items.map(toChatMessageItem) : [],
    hasMore: Boolean(data.hasMore),
  }
}

export async function markAsRead(conversationKey: string): Promise<InboxConversation> {
  const data = await requestInboxCommand<InboxWebSocketConversationKeyPayload, InboxConversationResponse>(
    'mark_read',
    { conversationKey },
  )
  return toInboxConversation(data)
}

export async function takeoverConversation(conversationKey: string, body?: TakeoverConversationBody): Promise<InboxConversation> {
  const data = await requestInboxCommand<InboxWebSocketTakeoverConversationPayload, InboxConversationResponse>(
    'takeover_conversation',
    { conversationKey, ...(body ?? {}) },
  )
  return toInboxConversation(data)
}

export async function releaseConversation(conversationKey: string, body?: ReleaseConversationBody): Promise<InboxConversation> {
  const data = await requestInboxCommand<InboxWebSocketStateReasonPayload, InboxConversationResponse>(
    'release_conversation',
    { conversationKey, ...(body ?? {}) },
  )
  return toInboxConversation(data)
}

export async function pinConversation(conversationKey: string, pinned: boolean, reason?: string): Promise<InboxConversation> {
  const data = await requestInboxCommand<InboxWebSocketPinConversationPayload, InboxConversationResponse>(
    'pin_conversation',
    { conversationKey, pinned, ...(reason ? { reason } : {}) },
  )
  return toInboxConversation(data)
}

export async function sendMessage(conversationKey: string, body: SendMessageBody): Promise<InboxSendAttempt> {
  const data = await requestInboxCommand<InboxWebSocketSendMessagePayload, InboxSendAttemptResponse>(
    'send_message',
    {
      conversationKey,
      text: body.text,
      idempotencyKey: body.clientRequestId,
    },
  )
  return toInboxSendAttempt(data)
}
