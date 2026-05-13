import { requestInboxCommand } from './inbox'
import type {
  InboxSidebarSnapshotResponse,
  InboxWebSocketEvent,
  InboxWebSocketSidebarRefreshPayload,
  InboxWebSocketSidebarStatusEventPayload,
} from '@/types'

export const INBOX_SIDEBAR_STATUS_EVENT_TYPES = ['sidebar_invalidated', 'sidebar_ready', 'sidebar_failed'] as const

export type InboxSidebarStatusEventType = (typeof INBOX_SIDEBAR_STATUS_EVENT_TYPES)[number]
export type InboxSidebarStatusEvent = InboxWebSocketEvent<InboxSidebarStatusEventType>

export async function fetchSidebarSnapshot(conversationKey: string): Promise<InboxSidebarSnapshotResponse> {
  return requestInboxCommand<{ conversationKey: string }, InboxSidebarSnapshotResponse>('fetch_sidebar_snapshot', { conversationKey })
}

export async function refreshSidebarInsight(conversationKey: string): Promise<InboxSidebarSnapshotResponse> {
  return requestInboxCommand<InboxWebSocketSidebarRefreshPayload, InboxSidebarSnapshotResponse>('refresh_sidebar_insight', {
    conversationKey,
    reason: 'manual_refresh',
  })
}

export async function refreshSidebarSuggestions(conversationKey: string): Promise<InboxSidebarSnapshotResponse> {
  return requestInboxCommand<InboxWebSocketSidebarRefreshPayload, InboxSidebarSnapshotResponse>('refresh_sidebar_suggestions', {
    conversationKey,
    reason: 'manual_refresh',
  })
}

export function isInboxSidebarStatusEvent(event: InboxWebSocketEvent): event is InboxSidebarStatusEvent {
  return INBOX_SIDEBAR_STATUS_EVENT_TYPES.includes(event.eventType as InboxSidebarStatusEventType)
}

export function getInboxSidebarStatusPayload(event: InboxSidebarStatusEvent): InboxWebSocketSidebarStatusEventPayload {
  return event.payload
}

export function getInboxSidebarStatusRevision(
  status: Pick<InboxWebSocketSidebarStatusEventPayload, 'insightRevisionKey' | 'suggestionRevisionKey' | 'generatedAt'>,
): string | null {
  if (status.insightRevisionKey === null && status.suggestionRevisionKey === null && status.generatedAt === null) {
    return null
  }

  return [
    status.insightRevisionKey ?? '',
    status.suggestionRevisionKey ?? '',
    status.generatedAt ?? '',
  ].join('::')
}
