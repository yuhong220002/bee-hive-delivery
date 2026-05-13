import { describe, expect, it, vi } from 'vitest'

import {
  fetchSidebarSnapshot,
  getInboxSidebarStatusPayload,
  getInboxSidebarStatusRevision,
  isInboxSidebarStatusEvent,
  refreshSidebarInsight,
  refreshSidebarSuggestions,
} from './inboxSidebarApi'
import type { InboxSidebarSnapshotResponse, InboxWebSocketEvent } from '@/types'

const requestInboxCommandMock = vi.hoisted(() => vi.fn())

vi.mock('./inbox', () => ({
  requestInboxCommand: requestInboxCommandMock,
}))

describe('inboxSidebarApi', () => {
  it('sends sidebar websocket commands with the expected payloads', async () => {
    const snapshot: InboxSidebarSnapshotResponse = {
      profile: {
        displayName: 'Amy',
        avatar: null,
        tags: '[]',
        level: null,
        mood: null,
        intent: null,
        stage: null,
        status: 'active',
      },
      insight: {
        state: 'pending',
        payload: null,
      },
      suggestedReplies: {
        state: 'hidden',
        payload: null,
      },
      status: {
        conversationKey: 'conversation-1',
        customerKey: 'customer-1',
        claimState: 'unclaimed',
        insightRevisionKey: 'insight-rev-1',
        suggestionRevisionKey: 'suggestion-rev-1',
        failureReason: null,
        generatedAt: null,
        lastTriggeredAt: 1711612810000,
        expiresAt: null,
      },
    }
    requestInboxCommandMock.mockResolvedValue(snapshot)

    await fetchSidebarSnapshot('conversation-1')
    await refreshSidebarInsight('conversation-1')
    await refreshSidebarSuggestions('conversation-1')

    expect(requestInboxCommandMock).toHaveBeenNthCalledWith(1, 'fetch_sidebar_snapshot', { conversationKey: 'conversation-1' })
    expect(requestInboxCommandMock).toHaveBeenNthCalledWith(2, 'refresh_sidebar_insight', {
      conversationKey: 'conversation-1',
      reason: 'manual_refresh',
    })
    expect(requestInboxCommandMock).toHaveBeenNthCalledWith(3, 'refresh_sidebar_suggestions', {
      conversationKey: 'conversation-1',
      reason: 'manual_refresh',
    })
  })

  it('treats sidebar websocket events as metadata-only status signals', () => {
    const event: InboxWebSocketEvent<'sidebar_ready'> = {
      type: 'event',
      eventType: 'sidebar_ready',
      cursor: '101',
      timestamp: 1711612810000,
      payload: {
        conversationKey: 'conversation-1',
        insightStatus: 'ready',
        suggestionStatus: 'pending',
        insightRevisionKey: 'insight-rev-1',
        suggestionRevisionKey: 'suggestion-rev-1',
        generatedAt: 1711612809000,
      },
    }

    expect(isInboxSidebarStatusEvent(event)).toBe(true)
    const payload = getInboxSidebarStatusPayload(event)
    expect(Object.keys(payload)).toEqual([
      'conversationKey',
      'insightStatus',
      'suggestionStatus',
      'insightRevisionKey',
      'suggestionRevisionKey',
      'generatedAt',
    ])
    expect(payload).not.toHaveProperty('profile')
    expect(payload).not.toHaveProperty('insight')
    expect(payload).not.toHaveProperty('suggestedReplies')
    expect(getInboxSidebarStatusRevision(payload)).toBe('insight-rev-1::suggestion-rev-1::1711612809000')
  })

  it('returns null when sidebar revision metadata is absent', () => {
    expect(getInboxSidebarStatusRevision({
      insightRevisionKey: null,
      suggestionRevisionKey: null,
      generatedAt: null,
    })).toBeNull()
  })

  it('ignores non-sidebar websocket events', () => {
    const event: InboxWebSocketEvent<'message_created'> = {
      type: 'event',
      eventType: 'message_created',
      cursor: '99',
      timestamp: 1711612810000,
      payload: {
        conversationKey: 'conversation-1',
        messageId: 'msg-1',
        message: {
          id: 'msg-1',
          conversationKey: 'conversation-1',
          direction: 'INBOUND',
          senderRole: 'CUSTOMER',
          senderName: 'Amy',
          messageType: 'TEXT',
          textContent: 'hello',
          structuredContentJson: null,
          mediaJson: null,
          occurredAt: 1711612810000,
          recalled: false,
        },
      },
    }

    expect(isInboxSidebarStatusEvent(event)).toBe(false)
  })
})
