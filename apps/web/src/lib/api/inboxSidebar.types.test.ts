import { describe, expect, expectTypeOf, it } from 'vitest'

import type {
  InboxSidebarInsightState,
  InboxSidebarProfile,
  InboxSidebarSnapshotResponse,
  InboxSidebarSuggestedRepliesState,
} from '@/types'
import { INBOX_SIDEBAR_TEST_IDS } from '@/types'

describe('inbox sidebar types', () => {
  it('matches the aggregate contract and keeps only the safe profile fields', () => {
    const snapshot: InboxSidebarSnapshotResponse = {
      profile: {
        displayName: 'Amy',
        avatar: 'https://cdn.example.com/avatar.png',
        tags: '["VIP","复购"]',
        level: 'vip',
        mood: 'positive',
        intent: 'purchase',
        stage: 'decision',
        status: 'active',
      },
      insight: {
        state: 'ready',
        payload: '{"summary":"客户正在询价"}',
      },
      suggestedReplies: {
        state: 'hidden',
        payload: '[]',
      },
      status: {
        conversationKey: 'conversation-1',
        customerKey: 'customer-1',
        claimState: 'claimed',
        insightRevisionKey: 'insight-rev-1',
        suggestionRevisionKey: 'suggestion-rev-1',
        failureReason: null,
        generatedAt: 1711612800000,
        lastTriggeredAt: 1711612810000,
        expiresAt: 1711616400000,
      },
    }

    expect(Object.keys(snapshot)).toEqual(['profile', 'insight', 'suggestedReplies', 'status'])
    expect(Object.keys(snapshot.profile)).toEqual([
      'displayName',
      'avatar',
      'tags',
      'level',
      'mood',
      'intent',
      'stage',
      'status',
    ])
    expect(snapshot.profile).not.toHaveProperty('phone')
    expect(snapshot.profile).not.toHaveProperty('wechatId')
    expect(snapshot.suggestedReplies.state).toBe('hidden')
    expect(snapshot.insight.state).toBe('ready')
  })

  it('pins the supported section states and reserved test ids', () => {
    const insightStates: InboxSidebarInsightState[] = ['pending', 'ready', 'failed', 'stale', 'skipped']
    const suggestedRepliesStates: InboxSidebarSuggestedRepliesState[] = ['hidden', 'pending', 'ready', 'failed', 'stale']

    expect(insightStates).toEqual(['pending', 'ready', 'failed', 'stale', 'skipped'])
    expect(suggestedRepliesStates).toEqual(['hidden', 'pending', 'ready', 'failed', 'stale'])
    expect(INBOX_SIDEBAR_TEST_IDS).toEqual({
      profileCard: 'sidebar-profile-card',
      orderPlaceholder: 'sidebar-order-placeholder',
      insightSection: 'sidebar-insight-section',
      suggestionsSection: 'sidebar-suggestions-section',
      refreshBadge: 'sidebar-refresh-badge',
    })

    expectTypeOf<InboxSidebarProfile>().toMatchTypeOf<{
      displayName: string | null
      avatar: string | null
      tags: string | null
      level: string | null
      mood: string | null
      intent: string | null
      stage: string | null
      status: string | null
    }>()
  })
})
