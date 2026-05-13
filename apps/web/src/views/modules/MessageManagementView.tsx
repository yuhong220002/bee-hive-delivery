import type { MouseEvent } from 'react'
import { useEffect, useRef, useState } from 'react'
import { Bot, Paperclip, Pin, PinOff, RefreshCw, SendHorizonal, Smile, UserCircle2, MessageSquare } from 'lucide-react'

import {
  connectInboxRealtime,
  fetchConversations,
  fetchMessages,
  markAsRead,
  pinConversation,
  releaseConversation,
  sendMessage,
  subscribeInboxConnectionState,
  subscribeInboxEvents,
  takeoverConversation,
} from '@/lib/api/inbox'
import {
  fetchSidebarSnapshot,
  getInboxSidebarStatusPayload,
  getInboxSidebarStatusRevision,
  isInboxSidebarStatusEvent,
  refreshSidebarInsight,
  refreshSidebarSuggestions,
} from '@/lib/api/inboxSidebarApi'
import type { InboxSidebarStatusEvent } from '@/lib/api/inboxSidebarApi'
import { INBOX_SIDEBAR_TEST_IDS } from '@/types'
import type { ChatMessageItem, InboxConversation, InboxConversationResponse, InboxSidebarSnapshotResponse, SenderRole, SessionFilterKey } from '@/types'
import { getWecomAccounts, type WecomAccount } from '@/lib/wecomService'

const FILTER_TABS: Array<{ key: SessionFilterKey; label: string }> = [
  { key: 'all', label: '全部' },
  { key: 'manual', label: '转人工' },
]

const SIDEBAR_INVALIDATION_REFETCH_DELAY_MS = 400

const TIMELINE_CACHE_KEY = 'inbox_timeline_cache'
const MAX_CACHED_CONVERSATIONS = 5

type CachedTimeline = {
  items: ChatMessageItem[]
  hasMore: boolean
  scrollTop: number
  lastAccessedAt: number
}

function loadTimelineCache(): Map<string, CachedTimeline> {
  try {
    const raw = localStorage.getItem(TIMELINE_CACHE_KEY)
    return raw ? new Map(JSON.parse(raw) as [string, CachedTimeline][]) : new Map()
  } catch {
    return new Map()
  }
}

function saveTimelineCache(cache: Map<string, CachedTimeline>) {
  try {
    localStorage.setItem(TIMELINE_CACHE_KEY, JSON.stringify([...cache]))
  } catch {
    // localStorage full or unavailable
  }
}

function cacheTimeline(conversationKey: string, data: { items: ChatMessageItem[]; hasMore: boolean }, scrollTop: number) {
  const cache = loadTimelineCache()
  if (cache.has(conversationKey)) {
    cache.delete(conversationKey)
  }
  while (cache.size >= MAX_CACHED_CONVERSATIONS) {
    const oldest = [...cache.entries()].sort((a, b) => a[1].lastAccessedAt - b[1].lastAccessedAt)[0]
    cache.delete(oldest[0])
  }
  cache.set(conversationKey, { items: data.items, hasMore: data.hasMore, scrollTop, lastAccessedAt: Date.now() })
  saveTimelineCache(cache)
}

function getCachedTimeline(conversationKey: string): CachedTimeline | null {
  const cache = loadTimelineCache()
  const cached = cache.get(conversationKey)
  if (cached) {
    cached.lastAccessedAt = Date.now()
    cache.set(conversationKey, cached)
    saveTimelineCache(cache)
  }
  return cached ?? null
}

function clearTimelineCache(conversationKey: string) {
  const cache = loadTimelineCache()
  cache.delete(conversationKey)
  saveTimelineCache(cache)
}

function MessageManagementView() {
  const [conversations, setConversations] = useState<InboxConversation[]>([])
  const [selectedConversation, setSelectedConversation] = useState<InboxConversation | null>(null)
  const [timelineItems, setTimelineItems] = useState<ChatMessageItem[]>([])
  const [transientOutboundItems, setTransientOutboundItems] = useState<TransientOutboundItem[]>([])
  const [timelineHasMore, setTimelineHasMore] = useState(false)
  const [inputValue, setInputValue] = useState('')
  const [activeFilter, setActiveFilter] = useState<SessionFilterKey>('all')
  const [isListLoading, setIsListLoading] = useState(true)
  const [isTimelineLoading, setIsTimelineLoading] = useState(false)
  const [listError, setListError] = useState<string | null>(null)
  const [timelineError, setTimelineError] = useState<string | null>(null)
  const [pinError, setPinError] = useState<string | null>(null)
  const [pinningConversationKey, setPinningConversationKey] = useState<string | null>(null)
  const [serviceModeActionConversationKey, setServiceModeActionConversationKey] = useState<string | null>(null)
  const [serviceModeError, setServiceModeError] = useState<string | null>(null)
  const [sendNotice, setSendNotice] = useState<string | null>(null)
  const [realtimeNotice, setRealtimeNotice] = useState<string | null>(null)
  const [timelineReloadToken, setTimelineReloadToken] = useState(0)
  const [sidebarStateByConversation, setSidebarStateByConversation] = useState<Record<string, SidebarConversationState>>({})
  const [agentAccounts, setAgentAccounts] = useState<WecomAccount[]>([])
  const [selectedAccountId, setSelectedAccountId] = useState<string | null>(null)
  const [aiChatMessages, setAiChatMessages] = useState<AiChatMessage[]>([])
  const [aiChatInput, setAiChatInput] = useState('')
  const [aiChatLoading, setAiChatLoading] = useState(false)

  const listRequestSequenceRef = useRef(0)
  const timelineRequestSequenceRef = useRef(0)
  const activeFilterRef = useRef<SessionFilterKey>('all')
  const conversationsRef = useRef<InboxConversation[]>([])
  const selectedConversationKeyRef = useRef<string | null>(null)
  const reconnectTimerRef = useRef<number | ReturnType<typeof setTimeout> | null>(null)
  const hasConnectedOnceRef = useRef(false)
  const isFirstFilterEffectRef = useRef(true)
  const timelineEndRef = useRef<HTMLDivElement | null>(null)
  const sidebarRequestSequenceRef = useRef<Record<string, number>>({})
  const sidebarQueuedRefetchRef = useRef<Record<string, boolean>>({})
  const sidebarRefetchTimerRef = useRef<Record<string, number | ReturnType<typeof setTimeout>>>({})
  const prevTimelineLengthRef = useRef<number>(0)

  const activeConversation = selectedConversation ?? conversations[0] ?? null
  const activeMode = activeConversation
    ? activeConversation.serviceMode
    : 'ai'
  const activeConversationKey = activeConversation?.conversationKey ?? null
  const activeConversationTitle = activeConversation?.title ?? '未选择会话'
  const activeConversationSubtitle = activeConversation?.subtitle || activeConversation?.lastMessagePreview || '客户画像 / 订单信息 / AI 建议即将上线'
  const activeConversationUnreadCount = activeConversation?.unreadCount ?? 0
  const activeCustomerAvatar = activeConversation ? getAvatarLabel(activeConversation) : '客'
  const isServiceModeActionPending = activeConversationKey !== null && serviceModeActionConversationKey === activeConversationKey
  const activeTransientOutboundItems = transientOutboundItems.filter((item) => item.conversationKey === activeConversationKey)
  const activeSidebarState = activeConversationKey
    ? sidebarStateByConversation[activeConversationKey] ?? EMPTY_SIDEBAR_STATE
    : EMPTY_SIDEBAR_STATE
  const activeSidebarSnapshot = activeSidebarState.snapshot
  const activeSidebarTags = parseSidebarTags(activeSidebarSnapshot?.profile.tags ?? null)
  const activeInsightPayload = parseSidebarInsightPayload(activeSidebarSnapshot?.insight.payload ?? null)
  const activeSuggestionItems = getVisibleSidebarSuggestions(activeSidebarSnapshot)
  const activeInsightState = getEffectiveInsightState(activeSidebarState)
  const activeSuggestionState = getEffectiveSuggestionState(activeSidebarState)
  const suggestionRefreshDisabled = (
    !activeConversationKey
    || activeSidebarState.isFetching
  )
  const insightRefreshDisabled = !activeConversationKey || activeSidebarState.isFetching
  const timelineEntries = buildTimelineEntries(timelineItems, activeTransientOutboundItems)
  const activeTimelineTailKey = timelineEntries.length > 0
    ? timelineEntries[timelineEntries.length - 1]?.stableId ?? null
    : null

  useEffect(() => {
    activeFilterRef.current = activeFilter

    if (isFirstFilterEffectRef.current) {
      isFirstFilterEffectRef.current = false
      return
    }

    void synchronizeSnapshot('filter')
  }, [activeFilter])

  useEffect(() => {
    getWecomAccounts()
      .then((accounts) => {
        setAgentAccounts(accounts)
        if (accounts.length > 0 && !selectedAccountId) {
          setSelectedAccountId(accounts[0].accountId || accounts[0].id)
        }
      })
      .catch(() => {})
  }, [])

  const isFirstAgentEffectRef = useRef(true)
  useEffect(() => {
    if (!selectedAccountId) return

    if (isFirstAgentEffectRef.current) {
      isFirstAgentEffectRef.current = false
      return
    }

    void loadConversations(activeFilterRef.current, { preferredConversationKey: null })
  }, [selectedAccountId])

  useEffect(() => {
    const unsubscribeEvents = subscribeInboxEvents((event) => {
      if (isInboxSidebarStatusEvent(event)) {
        handleSidebarStatusEvent(event)
        return
      }

      switch (event.eventType) {
        case 'conversation_updated': {
          const payload = event.payload as { conversation: InboxConversationResponse }
          applyConversationUpdate(toRealtimeConversation(payload.conversation))
          break
        }
        case 'message_created': {
          const payload = event.payload as { message: ChatMessageItem }
          const message = payload.message
          setTransientOutboundItems((current) => removeMergedTransientOutboundItem(current, message))

          if (message.conversationKey !== selectedConversationKeyRef.current) {
            return
          }

          setTimelineError(null)
          setIsTimelineLoading(false)
          setTimelineItems((current) => {
            if (current.some((item) => item.id === message.id)) {
              return current
            }
            return [...current, message]
          })

          // Update localStorage cache
          const cache = loadTimelineCache()
          const cached = cache.get(message.conversationKey)
          if (cached) {
            if (!cached.items.some((item) => item.id === message.id)) {
              cached.items = [...cached.items, message]
            }
            cache.set(message.conversationKey, cached)
            saveTimelineCache(cache)
          }
          break
        }
        case 'message_send_status_changed': {
          // Originator completion belongs to the send_message ack. Send-status events stay on the
          // shared websocket channel for observer reconciliation, but this view must not re-finalize
          // the local transient item and override a newer retry or the ack outcome.
          break
        }
      }
    })

    const unsubscribeConnection = subscribeInboxConnectionState((state) => {
      if (state === 'connected') {
        hasConnectedOnceRef.current = true
        clearReconnectTimer()
        return
      }

      if (state === 'connecting' && hasConnectedOnceRef.current) {
        setRealtimeNotice('实时连接恢复中...')
        return
      }

      if (state === 'disconnected' && hasConnectedOnceRef.current) {
        setRealtimeNotice('实时连接已断开，正在重连...')
        scheduleReconnect()
      }
    })

    void synchronizeSnapshot('initial')

    return () => {
      unsubscribeEvents()
      unsubscribeConnection()
      clearReconnectTimer()
      clearSidebarRefetchTimers()
    }
  }, [])

  useEffect(() => {
    if (!activeConversationKey) {
      return
    }

    void loadSidebarSnapshot(activeConversationKey)
  }, [activeConversationKey])

  useEffect(() => {
    if (!activeConversationKey) {
      return
    }

    const conversationKey = activeConversationKey

    // 先检查缓存，有缓存直接恢复，不清空 state
    const cached = getCachedTimeline(conversationKey)
    if (cached) {
      setTimelineItems(cached.items)
      setTimelineHasMore(cached.hasMore)
      setIsTimelineLoading(false)
      requestAnimationFrame(() => {
        if (timelineEndRef.current) {
          timelineEndRef.current.scrollTop = cached.scrollTop
        }
      })
      return
    }

    // 无缓存，清空并 fetch
    const requestSequence = timelineRequestSequenceRef.current + 1
    timelineRequestSequenceRef.current = requestSequence
    setTimelineItems([])
    setTimelineHasMore(false)
    setTimelineError(null)
    setIsTimelineLoading(true)

    void fetchMessages(conversationKey)
      .then((timeline) => {
        if (
          requestSequence !== timelineRequestSequenceRef.current
          || selectedConversationKeyRef.current !== conversationKey
        ) {
          return
        }

        setTimelineItems(Array.isArray(timeline.items) ? timeline.items : [])
        setTimelineHasMore(Boolean(timeline.hasMore))

        if (timelineEndRef.current) {
          cacheTimeline(conversationKey, { items: Array.isArray(timeline.items) ? timeline.items : [], hasMore: Boolean(timeline.hasMore) }, timelineEndRef.current.scrollTop)
        }
      })
      .catch((error) => {
        if (
          requestSequence !== timelineRequestSequenceRef.current
          || selectedConversationKeyRef.current !== conversationKey
        ) {
          return
        }

        setTimelineItems([])
        setTimelineHasMore(false)
        setTimelineError(error instanceof Error ? error.message : '消息时间线加载失败')
      })
      .finally(() => {
        if (
          requestSequence === timelineRequestSequenceRef.current
          && selectedConversationKeyRef.current === conversationKey
        ) {
          setIsTimelineLoading(false)
        }
      })
  }, [activeConversationKey, timelineReloadToken])

  useEffect(() => {
    if (!activeConversationKey || !timelineEndRef.current) {
      return
    }

    const currentLength = timelineItems.length
    const prevLength = prevTimelineLengthRef.current
    prevTimelineLengthRef.current = currentLength

    // Only auto-scroll when timeline grows (new message arrived via WebSocket)
    // Don't scroll when loading from cache or when persisted messages update
    if (currentLength > prevLength && prevLength > 0) {
      timelineEndRef.current.scrollIntoView({ behavior: 'smooth', block: 'end' })
    }
  }, [activeConversationKey, timelineItems.length])

  function clearReconnectTimer() {
    if (reconnectTimerRef.current === null) {
      return
    }

    globalThis.clearTimeout(reconnectTimerRef.current)
    reconnectTimerRef.current = null
  }

  function scheduleReconnect() {
    if (reconnectTimerRef.current !== null) {
      return
    }

    reconnectTimerRef.current = globalThis.setTimeout(() => {
      reconnectTimerRef.current = null
      void synchronizeSnapshot('reconnect')
    }, 1000)
  }

  function getSidebarState(conversationKey: string) {
    return sidebarStateByConversation[conversationKey] ?? EMPTY_SIDEBAR_STATE
  }

  function updateSidebarState(
    conversationKey: string,
    updater: (current: SidebarConversationState) => SidebarConversationState,
  ) {
    const currentEntry = sidebarStateByConversation[conversationKey] ?? createEmptySidebarState()
    const nextEntry = updater(currentEntry)
    setSidebarStateByConversation((current) => ({ ...current, [conversationKey]: nextEntry }))
    return nextEntry
  }

  function clearSidebarRefetchTimer(conversationKey: string) {
    const timer = sidebarRefetchTimerRef.current[conversationKey]
    if (timer === undefined) {
      return
    }

    globalThis.clearTimeout(timer)
    delete sidebarRefetchTimerRef.current[conversationKey]
  }

  function clearSidebarRefetchTimers() {
    Object.keys(sidebarRefetchTimerRef.current).forEach((conversationKey) => {
      clearSidebarRefetchTimer(conversationKey)
    })
  }

  function scheduleSidebarRefetch(conversationKey: string) {
    if (sidebarRefetchTimerRef.current[conversationKey] !== undefined) {
      return
    }

    sidebarRefetchTimerRef.current[conversationKey] = globalThis.setTimeout(() => {
      delete sidebarRefetchTimerRef.current[conversationKey]

      if (selectedConversationKeyRef.current !== conversationKey) {
        return
      }

      void loadSidebarSnapshot(conversationKey, { force: true })
    }, SIDEBAR_INVALIDATION_REFETCH_DELAY_MS)
  }

  async function loadSidebarSnapshot(conversationKey: string, options: { force?: boolean } = {}) {
    const currentEntry = getSidebarState(conversationKey)

    if (currentEntry.isFetching) {
      if (options.force || currentEntry.isStale || currentEntry.snapshot === null) {
        sidebarQueuedRefetchRef.current[conversationKey] = true
      }
      return
    }

    if (!options.force && currentEntry.snapshot !== null && !currentEntry.isStale) {
      return
    }

    delete sidebarQueuedRefetchRef.current[conversationKey]

    const requestSequence = (sidebarRequestSequenceRef.current[conversationKey] ?? 0) + 1
    sidebarRequestSequenceRef.current[conversationKey] = requestSequence

    updateSidebarState(conversationKey, (entry) => ({
      ...entry,
      isFetching: true,
      loadError: null,
    }))

    try {
      const snapshot = await fetchSidebarSnapshot(conversationKey)
      if (sidebarRequestSequenceRef.current[conversationKey] !== requestSequence) {
        return
      }

      applySidebarSnapshot(conversationKey, snapshot)
    }
    catch (error) {
      if (sidebarRequestSequenceRef.current[conversationKey] !== requestSequence) {
        return
      }

      updateSidebarState(conversationKey, (entry) => ({
        ...entry,
        isFetching: false,
        isStale: true,
        loadError: entry.snapshot === null ? (error instanceof Error ? error.message : '侧边栏加载失败，可点击"刷新洞察"重试。') : null,
      }))
    }
    finally {
      if (
        sidebarQueuedRefetchRef.current[conversationKey]
        && selectedConversationKeyRef.current === conversationKey
      ) {
        delete sidebarQueuedRefetchRef.current[conversationKey]
        void loadSidebarSnapshot(conversationKey, { force: true })
      }
    }
  }

  function applySidebarSnapshot(conversationKey: string, snapshot: InboxSidebarSnapshotResponse) {
    updateSidebarState(conversationKey, (entry) => ({
      ...entry,
      snapshot,
      isFetching: false,
      isStale: false,
      loadError: null,
      lastLoadedRevision: getInboxSidebarStatusRevision(snapshot.status),
    }))
  }

  async function handleSidebarRefresh(section: 'insight' | 'suggestions') {
    if (!activeConversationKey) {
      return
    }

    if (section === 'suggestions' && suggestionRefreshDisabled) {
      return
    }

    const conversationKey = activeConversationKey
    const currentEntry = getSidebarState(conversationKey)

    if (currentEntry.isFetching) {
      return
    }

    updateSidebarState(conversationKey, (entry) => ({
      ...entry,
      isFetching: true,
      isStale: entry.snapshot !== null || entry.isStale,
      loadError: null,
    }))

    try {
      const snapshot = section === 'insight'
        ? await refreshSidebarInsight(conversationKey)
        : await refreshSidebarSuggestions(conversationKey)

      applySidebarSnapshot(conversationKey, snapshot)
    }
    catch (error) {
      updateSidebarState(conversationKey, (entry) => ({
        ...entry,
        isFetching: false,
        isStale: true,
        loadError: entry.snapshot === null ? (error instanceof Error ? error.message : '侧边栏加载失败，可点击"刷新洞察"重试。') : null,
      }))
    }
  }

  function handleSidebarStatusEvent(event: InboxSidebarStatusEvent) {
    const payload = getInboxSidebarStatusPayload(event)
    const eventRevision = getInboxSidebarStatusRevision(payload)

    const nextEntry = updateSidebarState(payload.conversationKey, (entry) => {
      const shouldMarkStale = entry.snapshot === null || event.eventType === 'sidebar_invalidated' || eventRevision !== entry.lastLoadedRevision

      return {
        ...entry,
        isStale: shouldMarkStale || entry.isStale,
        lastEventAt: event.timestamp,
      }
    })

    if (selectedConversationKeyRef.current !== payload.conversationKey) {
      return
    }

    if (event.eventType === 'sidebar_invalidated') {
      scheduleSidebarRefetch(payload.conversationKey)
      return
    }

    clearSidebarRefetchTimer(payload.conversationKey)

    if (nextEntry.snapshot === null || nextEntry.isStale || eventRevision !== nextEntry.lastLoadedRevision) {
      void loadSidebarSnapshot(payload.conversationKey, { force: true })
    }
  }

  function commitConversationState(nextConversations: InboxConversation[], nextSelectedConversation: InboxConversation | null) {
    conversationsRef.current = nextConversations
    selectedConversationKeyRef.current = nextSelectedConversation?.conversationKey ?? null
    setConversations(nextConversations)
    setSelectedConversation(nextSelectedConversation)
  }

  function applyConversationUpdate(updatedConversation: InboxConversation) {
    const nextConversations = reconcileConversationList(
      conversationsRef.current,
      updatedConversation,
      activeFilterRef.current,
    )
    const nextSelectedConversation = selectConversationFromList(
      nextConversations,
      selectedConversationKeyRef.current,
    )

    commitConversationState(nextConversations, nextSelectedConversation)
  }

  async function loadConversations(filter: SessionFilterKey, options: LoadConversationsOptions = {}) {
    const requestSequence = listRequestSequenceRef.current + 1
    listRequestSequenceRef.current = requestSequence
    setIsListLoading(true)
    setListError(null)

    try {
      const page = await fetchConversations({ filter: filter === 'all' ? undefined : filter, botId: selectedAccountId ?? undefined })
      if (requestSequence !== listRequestSequenceRef.current) {
        return
      }

      const nextConversations = sortConversations(page.content)
      const nextSelectedConversation = selectConversationFromList(
        nextConversations,
        options.preferredConversationKey === undefined
          ? selectedConversationKeyRef.current
          : options.preferredConversationKey,
      )

      commitConversationState(nextConversations, nextSelectedConversation)

      if (options.forceTimelineReload && nextSelectedConversation) {
        setTimelineReloadToken((current) => current + 1)
      }

      if (options.clearRealtimeNoticeOnSuccess) {
        setRealtimeNotice(null)
      }
    }
    catch (error) {
      if (requestSequence !== listRequestSequenceRef.current) {
        return
      }

      if (!options.preserveOnError) {
        commitConversationState([], null)
      }
      setListError(error instanceof Error ? error.message : '会话列表加载失败')
    }
    finally {
      if (requestSequence === listRequestSequenceRef.current) {
        setIsListLoading(false)
      }
    }
  }

  async function synchronizeSnapshot(reason: SnapshotSyncReason) {
    if (reason === 'reconnect') {
      setRealtimeNotice('实时连接恢复中...')
    }

    try {
      await connectInboxRealtime()
    }
    catch (error) {
      clearReconnectTimer()
      setListError(error instanceof Error ? error.message : '会话列表加载失败')
      setIsListLoading(false)

      if (reason === 'reconnect') {
        setRealtimeNotice('实时连接恢复失败，正在重试...')
        scheduleReconnect()
      }
      else {
        commitConversationState([], null)
      }
      return
    }

    if (reason === 'reconnect') {
      setRealtimeNotice('实时连接已恢复，正在同步最新会话...')
    }

    await loadConversations(activeFilterRef.current, {
      preferredConversationKey: selectedConversationKeyRef.current,
      preserveOnError: reason === 'reconnect',
      forceTimelineReload: reason === 'reconnect',
      clearRealtimeNoticeOnSuccess: reason === 'reconnect',
    })
  }

  const handleModeToggle = (checked: boolean) => {
    if (!activeConversation || isServiceModeActionPending) {
      return
    }

    const conversationKey = activeConversation.conversationKey
    const action = checked ? releaseConversation : takeoverConversation

    setServiceModeActionConversationKey(conversationKey)
    setServiceModeError(null)

    void action(conversationKey)
      .then((updatedConversation) => {
        applyConversationUpdate(updatedConversation)
        if (updatedConversation.serviceMode === 'manual') {
          void loadSidebarSnapshot(conversationKey, { force: true })
        }
      })
      .catch((error) => {
        setServiceModeError(resolveServiceModeErrorMessage(error))
      })
      .finally(() => {
        setServiceModeActionConversationKey((current) => (
          current === conversationKey ? null : current
        ))
      })
  }

  const handleFilterChange = (filter: SessionFilterKey) => {
    if (filter !== activeFilter) {
      setActiveFilter(filter)
    }
  }

  const handleConversationSelect = async (conversation: InboxConversation) => {
    const prevKey = selectedConversationKeyRef.current
    if (prevKey && timelineEndRef.current) {
      const cache = loadTimelineCache()
      const cached = cache.get(prevKey)
      if (cached) {
        cached.scrollTop = timelineEndRef.current.scrollTop
        cache.set(prevKey, cached)
        saveTimelineCache(cache)
      }
    }

    selectedConversationKeyRef.current = conversation.conversationKey
    setSelectedConversation(conversation)
    setPinError(null)
    setServiceModeError(null)
    setSendNotice(null)

    try {
      const updatedConversation = await markAsRead(conversation.conversationKey)
      applyConversationUpdate(updatedConversation)
    }
    catch {
      if (selectedConversationKeyRef.current === conversation.conversationKey) {
        setSelectedConversation(conversation)
      }
    }
  }

  const handlePinToggle = async (event: MouseEvent<HTMLButtonElement>, conversation: InboxConversation) => {
    event.stopPropagation()
    setPinError(null)
    setPinningConversationKey(conversation.conversationKey)

    try {
      const updatedConversation = await pinConversation(conversation.conversationKey, !conversation.pinned)
      applyConversationUpdate(updatedConversation)
    }
    catch (error) {
      setPinError(error instanceof Error && error.message.trim() ? error.message : '置顶操作失败，请稍后重试')
    }
    finally {
      setPinningConversationKey((current) => (
        current === conversation.conversationKey ? null : current
      ))
    }
  }

  const sendButtonEnabled = Boolean(
    activeConversation
    && activeMode === 'manual'
    && inputValue.trim()
  )

  const composerPlaceholder = !activeConversation
    ? '请先选择会话'
    : activeMode !== 'manual'
      ? '请先切换到人工接管后发送消息'
      : '输入消息后点击发送'

  const sendButtonLabel = '发送消息'

  const sendTransientOutboundMessage = async (params: {
    localDraftId: string
    conversationKey: string
    text: string
  }) => {
    const attemptRequestId = createLocalIdentity()
    const nextTransientItem: TransientOutboundItem = {
      localDraftId: params.localDraftId,
      conversationKey: params.conversationKey,
      text: params.text,
      createdAt: Date.now(),
      attemptRequestId,
      sendState: 'sending',
      failureCode: null,
      failureMessage: null,
      retryable: false,
    }

    setTransientOutboundItems((current) => upsertTransientOutboundItem(current, nextTransientItem))
    setSendNotice(null)

    try {
      await sendMessage(params.conversationKey, { text: params.text, clientRequestId: attemptRequestId })
      setTransientOutboundItems((current) => finalizeTransientOutboundAttempt(current, params.localDraftId, attemptRequestId, 'sent'))
      setSendNotice('消息发送成功')
      setTimelineError(null)
    }
    catch (error) {
      const failureDetails = resolveTransientOutboundFailure(error)
      setTransientOutboundItems((current) => finalizeTransientOutboundAttempt(
        current,
        params.localDraftId,
        attemptRequestId,
        'failed',
        failureDetails,
      ))
      setSendNotice(null)
    }
  }

  const handleSendMessage = async () => {
    if (!activeConversation || activeMode !== 'manual' || !inputValue.trim()) {
      return
    }

    const text = inputValue.trim()
    const conversationKey = activeConversation.conversationKey
    setInputValue('')

    await sendTransientOutboundMessage({
      localDraftId: createLocalIdentity(),
      conversationKey,
      text,
    })
  }

  const handleRetryTransientMessage = (item: TransientOutboundItem) => {
    if (item.sendState !== 'failed' || !item.retryable || activeMode !== 'manual') {
      return
    }

    void sendTransientOutboundMessage({
      localDraftId: item.localDraftId,
      conversationKey: item.conversationKey,
      text: item.text,
    })
  }

  const handleSendAiChat = () => {
    const text = aiChatInput.trim()
    if (!text || aiChatLoading) return

    const userMsg: AiChatMessage = { id: `ai-chat-${Date.now()}`, role: 'user', content: text }
    setAiChatMessages((prev) => [...prev, userMsg])
    setAiChatInput('')
    setAiChatLoading(true)

    setTimeout(() => {
      const reply = generateAiOpsReply(text, activeConversationTitle)
      const botMsg: AiChatMessage = { id: `ai-chat-${Date.now()}-r`, role: 'assistant', content: reply }
      setAiChatMessages((prev) => [...prev, botMsg])
      setAiChatLoading(false)
    }, 800 + Math.random() * 700)
  }

  return (
    <section className="flex h-full min-h-0 flex-col border border-border/70 bg-white shadow-card">
      {/* 客服切换 - 全宽顶部栏 */}
      {agentAccounts.length > 1 && (
        <div className="flex shrink-0 items-center gap-2 border-b border-border/70 px-4 py-2">
          {agentAccounts.map((account) => {
            const accountId = account.accountId || account.id
            const isActive = accountId === selectedAccountId
            return (
              <button
                key={account.id}
                type="button"
                onClick={() => setSelectedAccountId(accountId)}
                className={`flex items-center gap-1.5 rounded-full px-3 py-1.5 text-[12px] font-medium transition ${
                  isActive
                    ? 'bg-primary/10 text-primary'
                    : 'text-muted-foreground hover:bg-muted/50 hover:text-foreground'
                }`}
              >
                <span className={`h-1.5 w-1.5 rounded-full ${account.onlineStatus === 'online' ? 'bg-success' : 'bg-muted-foreground/40'}`} />
                {account.name}
              </button>
            )
          })}
        </div>
      )}
      <div className="flex min-h-0 flex-1">
      <aside className="flex h-full w-[200px] shrink-0 flex-col border-r border-border/70">
        <div className="border-b border-border/70 px-2">
          <div className="flex items-center">
            {FILTER_TABS.map((tab) => {
              const active = activeFilter === tab.key

              return (
                <button
                  key={tab.key}
                  type="button"
                  onClick={() => handleFilterChange(tab.key)}
                  className={`flex flex-1 flex-col items-center py-2.5 text-center transition ${
                    active ? 'border-b-2 border-primary' : 'hover:bg-muted/40'
                  }`}
                >
                  <p className={`text-[11px] font-medium ${active ? 'text-primary' : 'text-muted-foreground'}`}>{tab.label}</p>
                </button>
              )
            })}
          </div>
        </div>

        <div className="min-h-0 flex-1 overflow-auto">
          {isListLoading && conversations.length === 0 ? (
            <div className="px-3 py-4 text-[11px] text-muted-foreground">加载会话中...</div>
          ) : null}

          {pinError ? (
            <div role="alert" className="border-b border-destructive/20 bg-destructive/5 px-3 py-2 text-[11px] text-destructive">
              {pinError}
            </div>
          ) : null}

          {realtimeNotice ? (
            <div role="status" className="border-b border-primary/15 bg-primary/5 px-3 py-2 text-[11px] text-primary">
              {realtimeNotice}
            </div>
          ) : null}

          {listError ? (
            <div className="space-y-2 px-3 py-4">
              <p className="text-[11px] text-destructive">{listError}</p>
              <button
                type="button"
                onClick={() => void synchronizeSnapshot('manual')}
                className="rounded-md border border-border/70 px-2 py-1 text-[11px] text-foreground transition hover:bg-muted/40"
              >
                重试
              </button>
            </div>
          ) : null}

          {!listError && !isListLoading && conversations.length === 0 ? (
            <div className="px-3 py-4 text-[11px] text-muted-foreground">暂无会话</div>
          ) : null}

          {conversations.map((conversation) => {
            const badges = getConversationBadges(conversation)
            const active = conversation.conversationKey === activeConversation?.conversationKey

            return (
              <div
                key={conversation.conversationKey}
                className={`flex items-start gap-2 border-b border-l-2 px-2.5 py-2.5 transition ${
                  active ? 'border-l-primary bg-muted/40' : 'border-l-transparent hover:bg-muted/30'
                }`}
              >
                <button
                  type="button"
                  data-testid={`conversation-row-${conversation.conversationKey}`}
                  onClick={() => void handleConversationSelect(conversation)}
                  className="flex min-w-0 flex-1 items-start gap-2 text-left"
                >
                  <div className="relative flex h-9 w-9 shrink-0 items-center justify-center rounded-md bg-muted text-[12px] font-semibold text-foreground">
                    {isAvatarUrl(conversation.avatar) ? (
                      // eslint-disable-next-line @next/next/no-img-element
                      <img src={conversation.avatar!} alt={conversation.title} className="h-full w-full overflow-hidden rounded-md object-cover" />
                    ) : (
                      getAvatarLabel(conversation)
                    )}
                    {conversation.unreadCount ? (
                      <span className="absolute -right-1 -top-1 flex h-4 w-4 items-center justify-center rounded-full bg-destructive text-[9px] font-medium text-white">
                        {conversation.unreadCount > 9 ? '9+' : conversation.unreadCount}
                      </span>
                    ) : null}
                  </div>
                  <div className="min-w-0 flex-1 overflow-hidden">
                    <div className="flex items-center gap-1.5 overflow-hidden whitespace-nowrap">
                      <p className="truncate text-[12px] font-medium text-foreground">{conversation.title}</p>
                      {badges.includes('manual') && (
                        <span className="shrink-0 rounded bg-warning px-1 py-0.5 text-[9px] font-medium text-white">人工</span>
                      )}
                      <span className="ml-auto shrink-0 text-[10px] text-muted-foreground">{formatConversationTime(conversation.lastMessageAt)}</span>
                    </div>
                    <p className="mt-0.5 truncate text-[11px] text-muted-foreground">{conversation.lastMessagePreview || conversation.subtitle}</p>
                  </div>
                </button>
                <button
                  type="button"
                  aria-label={conversation.pinned ? `取消置顶 ${conversation.title}` : `置顶 ${conversation.title}`}
                  aria-pressed={conversation.pinned}
                  disabled={pinningConversationKey === conversation.conversationKey}
                  onClick={(event) => void handlePinToggle(event, conversation)}
                  className="mt-0.5 flex h-6 w-6 shrink-0 items-center justify-center rounded-full text-muted-foreground transition hover:bg-muted hover:text-foreground disabled:cursor-not-allowed disabled:opacity-40"
                >
                  {conversation.pinned ? <PinOff className="h-3.5 w-3.5" /> : <Pin className="h-3.5 w-3.5" />}
                </button>
              </div>
            )
          })}
        </div>
      </aside>

      <section className="flex min-w-0 flex-1 border-r border-border/70">
        <div className="flex min-w-0 flex-1 flex-col overflow-hidden">
          <div className="flex items-center justify-between border-b border-border/70 px-4 py-2.5">
            <div>
              <div className="flex items-center gap-2">
                <h2 className="text-base font-semibold text-foreground">{activeConversationTitle}</h2>
                <span className="rounded-full bg-muted px-2 py-0.5 text-[11px] font-medium text-muted-foreground">{activeConversationUnreadCount}</span>
              </div>
              <p className="dashboard-subtitle mt-1">{activeConversationSubtitle}</p>
            </div>
          </div>

          <div className="min-h-0 flex-1 space-y-3 overflow-auto bg-[#f7f7f8] px-4 py-3" onScroll={() => {
            if (timelineEndRef.current && activeConversationKey) {
              const cache = loadTimelineCache()
              const cached = cache.get(activeConversationKey)
              if (cached) {
                cached.scrollTop = timelineEndRef.current.scrollTop
                cache.set(activeConversationKey, cached)
                saveTimelineCache(cache)
              }
            }
          }}>
            {isTimelineLoading ? (
              <div className="rounded-lg border border-dashed border-border/70 bg-white/70 px-4 py-3 text-center text-[12px] text-muted-foreground">
                加载消息时间线中...
              </div>
            ) : null}

            {!isTimelineLoading && timelineError ? (
              <div className="rounded-lg border border-destructive/30 bg-destructive/5 px-4 py-3 text-center text-[12px] text-destructive">
                {timelineError}
              </div>
            ) : null}

            {!isTimelineLoading && !timelineError && timelineHasMore ? (
              <div data-testid="timeline-has-more-hint" className="text-center text-[11px] text-muted-foreground">更早的消息可在服务端时间线中查看</div>
            ) : null}

            {!isTimelineLoading && !timelineError && timelineEntries.length === 0 ? (
              <div className="rounded-lg border border-dashed border-border/70 bg-white/70 px-4 py-3 text-center text-[12px] text-muted-foreground">
                暂无消息
              </div>
            ) : null}

            {!isTimelineLoading && !timelineError ? timelineEntries.map((entry) => {
              if (entry.kind === 'transient') {
                const timelineMessage = toTransientTimelineMessage(entry.item)

                return (
                  <div key={entry.item.localDraftId} data-testid={`transient-message-${entry.item.localDraftId}`} data-send-state={entry.item.sendState} data-alignment={timelineMessage.alignment} className="flex justify-end">
                    <div className="flex max-w-[84%] flex-row-reverse items-start gap-2">
                      <div className="flex h-8 w-8 shrink-0 items-center justify-center overflow-hidden rounded-md bg-[#dfe3ea] text-foreground">
                        <span className="text-[12px] font-semibold text-muted-foreground">{timelineMessage.avatarLabel}</span>
                      </div>
                      <div className="flex min-w-0 flex-col items-end">
                        <div className="mb-1 flex items-center justify-end gap-2">
                          <span className="text-[11px] font-medium text-muted-foreground">{timelineMessage.sender}</span>
                          <span className="text-[11px] text-muted-foreground">{timelineMessage.time}</span>
                        </div>
                        <div className={`rounded-[10px] px-3.5 py-2 shadow-sm ${timelineMessage.bubbleClass}`}>
                          <p className="whitespace-pre-wrap break-words text-[15px] leading-7">{timelineMessage.content}</p>
                        </div>
                        <div className="mt-1 flex items-center gap-2 text-[11px] text-muted-foreground">
                          <span className={entry.item.sendState === 'failed' ? 'text-destructive' : entry.item.sendState === 'sent' ? 'text-success' : ''}>
                            {timelineMessage.stateLabel}
                          </span>
                          {entry.item.sendState === 'failed' && entry.item.retryable ? (
                            <button
                              type="button"
                              onClick={() => handleRetryTransientMessage(entry.item)}
                              disabled={activeMode !== 'manual'}
                              aria-label={`重试发送 ${entry.item.text}`}
                              className="rounded border border-destructive/30 px-2 py-0.5 text-destructive transition hover:bg-destructive/5 disabled:cursor-not-allowed disabled:opacity-40"
                            >
                              重试
                            </button>
                          ) : null}
                          {entry.item.sendState === 'failed' && !entry.item.retryable ? (
                            <span data-testid={`transient-message-blocking-${entry.item.localDraftId}`} className="rounded border border-destructive/30 px-2 py-0.5 text-destructive">
                              不可重试
                            </span>
                          ) : null}
                        </div>
                        {entry.item.sendState === 'failed' && entry.item.failureMessage ? (
                          <p className="mt-1 max-w-full text-right text-[11px] text-destructive">{entry.item.failureMessage}</p>
                        ) : null}
                      </div>
                    </div>
                  </div>
                )
              }

              const message = entry.item
              const timelineMessage = toTimelineMessage(message, activeCustomerAvatar)

              if (timelineMessage.alignment === 'center') {
                return (
                  <div key={message.id} data-testid={`timeline-message-${message.id}`} data-alignment="center" className="flex justify-center">
                    <div className="max-w-[84%] rounded-full border border-border/70 bg-white/80 px-3 py-1.5 text-center text-[11px] text-muted-foreground shadow-sm">
                      <span className="font-medium text-foreground">{timelineMessage.sender}</span>
                      <span className="mx-1.5 text-border">·</span>
                      <span>{timelineMessage.time}</span>
                      <p className="mt-1 text-[12px] leading-5 text-muted-foreground">{timelineMessage.content}</p>
                    </div>
                  </div>
                )
              }

              const fromCustomer = timelineMessage.alignment === 'left'
              const bubbleClass = fromCustomer
                ? "relative border border-border/70 bg-white text-foreground after:absolute after:left-[-5px] after:top-3 after:h-2.5 after:w-2.5 after:rotate-45 after:border-b after:border-l after:border-border/70 after:bg-white after:content-['']"
                : "relative border border-[#dedee4] bg-[#ebebef] text-foreground after:absolute after:right-[-5px] after:top-3 after:h-2.5 after:w-2.5 after:rotate-45 after:border-r after:border-t after:border-[#dedee4] after:bg-[#ebebef] after:content-['']"

              return (
                <div key={message.id} data-testid={`timeline-message-${message.id}`} data-alignment={timelineMessage.alignment} className={`flex ${fromCustomer ? 'justify-start' : 'justify-end'}`}>
                  <div className={`flex max-w-[84%] gap-2 ${fromCustomer ? 'items-start' : 'flex-row-reverse items-start'}`}>
                    <div className={`flex h-8 w-8 shrink-0 items-center justify-center overflow-hidden rounded-md ${fromCustomer ? 'bg-white' : 'bg-[#dfe3ea] text-foreground'}`}>
                      {isAvatarUrl(timelineMessage.avatarLabel) ? (
                        // eslint-disable-next-line @next/next/no-img-element
                        <img src={timelineMessage.avatarLabel} alt="" className="h-full w-full object-cover" />
                      ) : (
                        <span className="text-[12px] font-semibold text-muted-foreground">
                          {timelineMessage.avatarLabel}
                        </span>
                      )}
                    </div>
                    <div className={`min-w-0 ${fromCustomer ? '' : 'items-end'} flex flex-col`}>
                      <div className={`mb-1 flex items-center gap-2 ${fromCustomer ? 'justify-start' : 'justify-end'}`}>
                        <span className="text-[11px] font-medium text-muted-foreground">{timelineMessage.sender}</span>
                        <span className="text-[11px] text-muted-foreground">{timelineMessage.time}</span>
                      </div>
                      <div className={`rounded-[10px] px-3.5 py-2 shadow-sm ${bubbleClass}`}>
                        <p className="whitespace-pre-wrap break-words text-[15px] leading-7">{timelineMessage.content}</p>
                      </div>
                    </div>
                  </div>
                </div>
              )
            }) : null}
            <div ref={timelineEndRef} aria-hidden="true" data-testid="timeline-end-anchor" />
          </div>

          <div className="shrink-0 border-t border-border/70 bg-white px-4 py-2.5">
            {serviceModeError ? (
              <div role="alert" className="mb-2 rounded-lg border border-destructive/20 bg-destructive/5 px-3 py-2 text-[11px] text-destructive">
                {serviceModeError}
              </div>
            ) : null}

            {sendNotice ? (
              <div className="mb-2 rounded-lg border border-success/20 bg-success/5 px-3 py-2 text-[11px] text-success">
                {sendNotice}
              </div>
            ) : null}

            <div className="rounded-lg border border-border/70 bg-muted/20 px-3 pb-1 pt-2">
              <textarea
                rows={3}
                value={inputValue}
                onChange={(e) => {
                  setInputValue(e.target.value)
                  if (sendNotice) {
                    setSendNotice(null)
                  }
                }}
                placeholder={composerPlaceholder}
                className="w-full resize-none bg-transparent px-1 py-2 text-sm text-foreground placeholder:text-muted-foreground focus:outline-none"
              />
              <div className="flex items-center justify-between pb-1">
                <button
                  type="button"
                  role="switch"
                  aria-checked={activeMode === 'ai'}
                  aria-label={activeMode === 'ai' ? '切换到人工接管' : '切换到AI接管'}
                  disabled={!activeConversation || isServiceModeActionPending}
                  onClick={() => handleModeToggle(activeMode !== 'ai')}
                  className={`flex items-center gap-1.5 rounded-full px-2.5 py-1 text-[11px] font-medium transition ${
                    activeMode === 'ai'
                      ? 'bg-success/12 text-success hover:bg-success/20'
                      : 'bg-primary/12 text-primary hover:bg-primary/20'
                  } disabled:cursor-not-allowed disabled:opacity-60`}
                >
                  {activeMode === 'ai' ? <Bot className="h-3 w-3" /> : <UserCircle2 className="h-3 w-3" />}
                  {activeMode === 'ai' ? 'AI接管' : '人工接管'}
                </button>
                <button
                  type="button"
                  disabled={!sendButtonEnabled}
                  aria-label={sendButtonLabel}
                  onClick={() => void handleSendMessage()}
                  className="flex h-7 w-7 items-center justify-center rounded-full bg-primary text-primary-foreground transition disabled:cursor-not-allowed disabled:opacity-40"
                >
                  <SendHorizonal className="h-3.5 w-3.5" />
                </button>
              </div>
            </div>
          </div>
        </div>
      </section>

      <aside
        data-testid="message-management-sidebar"
        data-sidebar-loaded={activeSidebarState.snapshot ? 'true' : 'false'}
        data-sidebar-fetching={activeSidebarState.isFetching ? 'true' : 'false'}
        data-sidebar-stale={activeSidebarState.isStale ? 'true' : 'false'}
        data-sidebar-revision={activeSidebarState.lastLoadedRevision ?? ''}
        data-sidebar-last-event-at={activeSidebarState.lastEventAt ?? ''}
        className="flex h-full w-[244px] shrink-0 flex-col overflow-auto"
      >
        <section className="border-b border-border/70 p-3">
          <div
            data-testid={INBOX_SIDEBAR_TEST_IDS.profileCard}
            className="rounded-md border border-border/70 bg-muted/20 p-3"
          >
            <div className="flex items-start gap-3">
              <div className="flex h-10 w-10 shrink-0 items-center justify-center overflow-hidden rounded-md bg-muted text-xs font-semibold text-foreground">
                {isAvatarUrl(activeSidebarSnapshot?.profile.avatar) ? (
                  // eslint-disable-next-line @next/next/no-img-element
                  <img src={activeSidebarSnapshot?.profile.avatar ?? ''} alt="客户头像" className="h-full w-full object-cover" />
                ) : (
                  getSidebarProfileAvatarLabel(activeSidebarSnapshot, activeConversationTitle)
                )}
              </div>
              <div className="min-w-0 flex-1">
                <div className="flex items-center gap-1.5 flex-wrap">
                  <p className="truncate text-xs font-semibold text-foreground">{activeSidebarSnapshot?.profile.displayName || activeConversationTitle}</p>
                  {activeSidebarSnapshot?.profile.level ? (
                    <span className="rounded bg-primary/10 px-1.5 py-0.5 text-[10px] font-medium text-primary">{activeSidebarSnapshot.profile.level}</span>
                  ) : null}
                  {activeConversation && (() => { const b = getConversationBadges(activeConversation); return b.includes('highRisk') ? <span className="shrink-0 rounded bg-destructive px-1.5 py-0.5 text-[10px] font-medium text-white">高风险</span> : b.includes('highIntent') ? <span className="shrink-0 rounded bg-success px-1.5 py-0.5 text-[10px] font-medium text-white">高意愿</span> : null })()}
                </div>
              </div>
            </div>

            {activeSidebarState.isFetching && !activeSidebarSnapshot ? (
              <div className="mt-3 space-y-2 animate-pulse">
                <div className="h-3 rounded bg-muted" />
                <div className="h-3 w-4/5 rounded bg-muted" />
                <div className="h-8 rounded bg-muted" />
              </div>
            ) : (
              <>
                <div className="mt-3 flex flex-wrap gap-1.5">
                  {buildSidebarProfileBadges(activeSidebarSnapshot).map((badge) => (
                    <span key={badge} className="rounded bg-white px-1.5 py-0.5 text-[10px] text-muted-foreground shadow-sm">
                      {badge}
                    </span>
                  ))}
                </div>

                {activeSidebarTags.length > 0 ? (
                  <div className="mt-3 flex flex-wrap gap-1.5">
                    {activeSidebarTags.map((tag) => (
                      <span key={tag} className="rounded border border-border/70 px-1.5 py-0.5 text-[10px] text-muted-foreground">
                        {tag}
                      </span>
                    ))}
                  </div>
                ) : null}
              </>
            )}
          </div>
        </section>

        <section className="flex grow flex-col overflow-hidden p-3">
            {/* AI 运营助手 */}
            <div className="flex flex-1 flex-col overflow-hidden rounded-md border border-border/70 bg-white/80">
              <div className="flex items-center gap-2 border-b border-border/70 px-3 py-2">
                  <MessageSquare className="h-3.5 w-3.5 text-primary" />
                  <p className="text-[10px] font-semibold text-foreground">AI 运营助手</p>
              </div>
              <div className="flex-1 overflow-auto px-3 py-2">
                {/* 推荐话术作为上下文 */}
                {activeSuggestionItems.length > 0 && (
                  <div className="mb-2.5 flex justify-start">
                    <div className="max-w-[90%] rounded-lg bg-primary/5 px-2.5 py-1.5">
                      <p className="text-[10px] font-medium text-primary">推荐话术</p>
                      <p className="mt-1 text-[11px] leading-5 text-foreground">{activeSuggestionItems[0].text}</p>
                      <button
                        type="button"
                        onClick={() => setInputValue(activeSuggestionItems[0].text)}
                        className="mt-1.5 rounded border border-primary/30 bg-white px-2 py-0.5 text-[10px] text-primary transition hover:bg-primary/5"
                      >
                        使用此话术
                      </button>
                    </div>
                  </div>
                )}
                {activeSuggestionState === 'pending' && activeSuggestionItems.length === 0 ? (
                  <div className="mb-2.5 flex justify-start">
                    <div className="rounded-lg bg-muted/50 px-2.5 py-1.5 text-[10px] text-muted-foreground animate-pulse">正在生成推荐话术...</div>
                  </div>
                ) : null}
                {activeSuggestionState === 'hidden' && aiChatMessages.length === 0 ? (
                  <p className="text-[10px] leading-4 text-muted-foreground">AI接管中，自动为您进行最优处理。如有疑问可在下方咨询。</p>
                ) : null}
                {activeSuggestionState !== 'hidden' && activeSuggestionItems.length === 0 && activeSuggestionState !== 'pending' && aiChatMessages.length === 0 ? (
                  <p className="mb-2 text-[10px] leading-4 text-muted-foreground">向 AI 运营助手咨询客户跟进策略、话术建议、转化技巧等。</p>
                ) : null}
                {aiChatMessages.length > 0 && (
                  <div className="space-y-2.5">
                    {aiChatMessages.map((msg) => (
                      <div key={msg.id} className={`flex ${msg.role === 'user' ? 'justify-end' : 'justify-start'}`}>
                        <div className={`max-w-[90%] rounded-lg px-2.5 py-1.5 text-[11px] leading-5 ${
                          msg.role === 'user'
                            ? 'bg-primary/10 text-primary'
                            : 'bg-muted/50 text-foreground'
                        }`}>
                          {msg.content}
                        </div>
                      </div>
                    ))}
                    {aiChatLoading && (
                      <div className="flex justify-start">
                        <div className="rounded-lg bg-muted/50 px-2.5 py-1.5 text-[10px] text-muted-foreground animate-pulse">思考中...</div>
                      </div>
                    )}
                  </div>
                )}
              </div>
              <div className="flex gap-1.5 border-t border-border/70 px-2 py-1.5">
                <input
                  type="text"
                  value={aiChatInput}
                  onChange={(e) => setAiChatInput(e.target.value)}
                  onKeyDown={(e) => { if (e.key === 'Enter' && !e.shiftKey && aiChatInput.trim()) { e.preventDefault(); handleSendAiChat() } }}
                  placeholder="输入问题..."
                  className="min-w-0 flex-1 rounded border border-border/70 bg-white px-2 py-1 text-[11px] text-foreground placeholder:text-muted-foreground focus:border-primary focus:outline-none"
                />
                <button
                  type="button"
                  disabled={!aiChatInput.trim() || aiChatLoading}
                  onClick={handleSendAiChat}
                  className="flex h-6 w-6 shrink-0 items-center justify-center rounded-full bg-primary text-primary-foreground transition disabled:cursor-not-allowed disabled:opacity-40"
                >
                  <SendHorizonal className="h-3 w-3" />
                </button>
              </div>
            </div>
          </section>
      </aside>
      </div>
    </section>
  )
}

type SnapshotSyncReason = 'initial' | 'filter' | 'manual' | 'reconnect'

type AiChatMessage = {
  id: string
  role: 'user' | 'assistant'
  content: string
}

const AI_OPS_REPLIES: Array<{ keywords: string[]; reply: string }> = [
  { keywords: ['转化', '成单', '下单', '购买'], reply: '针对转化提升，建议：1）识别客户犹豫信号后及时推送限时优惠；2）分享真实用户的使用前后对比案例；3）降低决策门槛，推荐体验装或小规格入门款。' },
  { keywords: ['话术', '怎么说', '回复', '怎么回'], reply: '建议采用"共情+专业+引导"三步法：先认可客户感受，再用数据或案例展示专业性，最后给出明确建议或下一步行动。避免直接催单，让客户感受到被服务而非被推销。' },
  { keywords: ['流失', '不回', '沉默', '冷'], reply: '沉默客户激活策略：1）3天未回复可发送护肤小贴士或新品资讯，避免纯销售内容；2）7天后推送专属优惠码；3）15天以上可尝试互动性内容如投票或问答。注意频率，每周不超过2次触达。' },
  { keywords: ['投诉', '不满', '差评', '过敏', '退'], reply: '处理投诉的关键步骤：1）第一时间表达歉意和理解；2）详细记录问题细节；3）给出明确解决方案和时间节点；4）跟进确认问题是否解决。这类客户处理得当反而会提升忠诚度。' },
  { keywords: ['跟进', '追', '回访'], reply: '跟进节奏建议：首单后24小时内确认收货体验；3天后询问使用感受；7天后推荐搭配产品；15天后推送复购优惠。每次跟进都要提供价值，而非单纯催促。' },
  { keywords: ['高价值', 'VIP', '会员', '重要'], reply: '高价值客户维护要点：1）定期1对1专属沟通；2）新品优先体验资格；3）生日/纪念日关怀；4）定期提供专业护肤方案。目标是让客户感受到专属服务，提升长期LTV。' },
]

function generateAiOpsReply(userInput: string, _customerName: string): string {
  const input = userInput.toLowerCase()
  const matched = AI_OPS_REPLIES.find((item) => item.keywords.some((kw) => input.includes(kw)))
  if (matched) return matched.reply
  const defaults = [
    '根据当前客户画像，建议保持专业且有温度的沟通风格。可以结合客户的历史咨询记录，针对性地推荐适合的产品方案。',
    '建议关注客户的互动频率和内容倾向。如果客户多次咨询同类产品，说明购买意向较强，可以适时推荐组合方案并说明性价比优势。',
    '当前阶段建议以建立信任为主。通过分享专业的护肤知识和真实案例，让客户感受到专业度，自然引导到产品推荐。',
  ]
  return defaults[Math.floor(Math.random() * defaults.length)]
}

type SidebarConversationState = {
  snapshot: InboxSidebarSnapshotResponse | null
  isFetching: boolean
  isStale: boolean
  loadError: string | null
  lastLoadedRevision: string | null
  lastEventAt: number | null
}

const EMPTY_SIDEBAR_STATE: SidebarConversationState = {
  snapshot: null,
  isFetching: false,
  isStale: false,
  loadError: null,
  lastLoadedRevision: null,
  lastEventAt: null,
}

type LoadConversationsOptions = {
  preferredConversationKey?: string | null
  preserveOnError?: boolean
  forceTimelineReload?: boolean
  clearRealtimeNoticeOnSuccess?: boolean
}

type TransientOutboundSendState = 'sending' | 'failed' | 'sent'

type TransientOutboundItem = {
  localDraftId: string
  conversationKey: string
  text: string
  createdAt: number
  attemptRequestId: string
  sendState: TransientOutboundSendState
  failureCode: string | null
  failureMessage: string | null
  retryable: boolean
}

type TimelineEntry =
  | { kind: 'persisted'; sortKey: number; stableId: string; item: ChatMessageItem }
  | { kind: 'transient'; sortKey: number; stableId: string; item: TransientOutboundItem }

function createEmptySidebarState(): SidebarConversationState {
  return { ...EMPTY_SIDEBAR_STATE }
}

type SidebarInsightPayload = {
  mood: string | null
  intent: string | null
  stage: string | null
  summary: string | null
  riskFlags: string[]
  reasonQuotes: string[]
}

type SidebarSuggestionItem = {
  text: string
  toneLabel: string
  useWhen: string
  notFor: string
}

function getEffectiveInsightState(sidebarState: SidebarConversationState) {
  if (sidebarState.snapshot) {
    return sidebarState.snapshot.insight.state
  }

  if (sidebarState.loadError) {
    return 'failed'
  }

  return 'pending'
}

function getEffectiveSuggestionState(sidebarState: SidebarConversationState) {
  if (sidebarState.snapshot) {
    return sidebarState.snapshot.suggestedReplies.state
  }

  if (sidebarState.loadError) {
    return 'failed'
  }

  return sidebarState.isFetching ? 'pending' : 'hidden'
}

function shouldShowSidebarRefreshBadge(sidebarState: SidebarConversationState) {
  return sidebarState.isStale || sidebarState.snapshot?.insight.state === 'stale' || sidebarState.snapshot?.suggestedReplies.state === 'stale'
}

function formatSidebarSectionStatus(state: 'pending' | 'ready' | 'failed' | 'stale' | 'hidden' | 'skipped') {
  switch (state) {
    case 'pending':
      return '生成中'
    case 'ready':
      return '已生成'
    case 'failed':
      return '生成失败'
    case 'stale':
      return '待刷新'
    case 'hidden':
      return '未接管'
    case 'skipped':
      return '已跳过'
    default:
      return '未知状态'
  }
}

function parseSidebarTags(rawTags: string | null) {
  return parseSidebarStringArray(rawTags)
}

function parseSidebarInsightPayload(rawPayload: string | null): SidebarInsightPayload | null {
  if (!rawPayload) {
    return null
  }

  try {
    const payload = JSON.parse(rawPayload) as Record<string, unknown>
    return {
      mood: readSidebarString(payload.mood),
      intent: readSidebarString(payload.intent),
      stage: readSidebarString(payload.stage),
      summary: readSidebarString(payload.summary),
      riskFlags: parseSidebarStringArray(payload.riskFlags),
      reasonQuotes: parseSidebarStringArray(payload.reasonQuotes),
    }
  }
  catch {
    return null
  }
}

function parseSidebarSuggestionsPayload(rawPayload: string | null) {
  if (!rawPayload) {
    return []
  }

  try {
    const payload = JSON.parse(rawPayload)
    if (!Array.isArray(payload)) {
      return []
    }

    return payload
      .map((item): SidebarSuggestionItem | null => {
        if (!item || typeof item !== 'object') {
          return null
        }

        const suggestion = item as Record<string, unknown>
        const text = readSidebarString(suggestion.text)
        if (!text) {
          return null
        }

        return {
          text,
          toneLabel: readSidebarString(suggestion.toneLabel) ?? '',
          useWhen: readSidebarString(suggestion.useWhen) ?? '',
          notFor: readSidebarString(suggestion.notFor) ?? '',
        }
      })
      .filter((item): item is SidebarSuggestionItem => item !== null)
  }
  catch {
    return []
  }
}

function getVisibleSidebarSuggestions(snapshot: InboxSidebarSnapshotResponse | null) {
  if (!snapshot) {
    return []
  }

  return parseSidebarSuggestionsPayload(snapshot.suggestedReplies.payload)
}

function hasSidebarInsightContent(payload: SidebarInsightPayload | null) {
  return Boolean(payload && (payload.summary || payload.riskFlags.length > 0 || payload.reasonQuotes.length > 0))
}

function buildSidebarProfileBadges(snapshot: InboxSidebarSnapshotResponse | null) {
  if (!snapshot) {
    return []
  }

  return [snapshot.profile.mood, snapshot.profile.intent, snapshot.profile.stage]
    .map((value) => value?.trim() ?? '')
    .filter(Boolean)
}

function getSidebarProfileAvatarLabel(snapshot: InboxSidebarSnapshotResponse | null, fallbackTitle: string) {
  const displayName = snapshot?.profile.displayName?.trim()
  if (displayName) {
    return displayName.slice(0, 1)
  }

  return fallbackTitle.trim().slice(0, 1) || '客'
}

function readSidebarString(value: unknown) {
  return typeof value === 'string' && value.trim() ? value.trim() : null
}

function parseSidebarStringArray(value: unknown) {
  if (Array.isArray(value)) {
    return value
      .filter((item): item is string => typeof item === 'string')
      .map((item) => item.trim())
      .filter(Boolean)
  }

  if (typeof value !== 'string' || !value.trim()) {
    return []
  }

  try {
    const parsed = JSON.parse(value)
    return Array.isArray(parsed)
      ? parsed
        .filter((item): item is string => typeof item === 'string')
        .map((item) => item.trim())
        .filter(Boolean)
      : []
  }
  catch {
    return []
  }
}

function createLocalIdentity() {
  if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
    return crypto.randomUUID()
  }

  return `${Date.now()}-${Math.random().toString(16).slice(2)}`
}

function resolveTransientOutboundFailure(error: unknown) {
  const fallbackMessage = '发送失败，请稍后重试'
  const failureCode = getErrorCode(error)
  const baseMessage = error instanceof Error && error.message.trim()
    ? error.message.trim()
    : fallbackMessage

  if (failureCode === 'LOCAL_PERSIST_FAILED') {
    return {
      failureCode,
      retryable: false,
      failureMessage: `${baseMessage}。消息可能已外发，请勿重试，请联系技术支持处理。`,
    }
  }

  return {
    failureCode,
    retryable: true,
    failureMessage: baseMessage,
  }
}

function buildTimelineEntries(messages: ChatMessageItem[], transientItems: TransientOutboundItem[]): TimelineEntry[] {
  return [
    ...messages.map((item) => ({
      kind: 'persisted' as const,
      sortKey: item.occurredAt,
      stableId: item.id,
      item,
    })),
    ...transientItems.map((item) => ({
      kind: 'transient' as const,
      sortKey: item.createdAt,
      stableId: item.localDraftId,
      item,
    })),
  ].sort((left, right) => (
    left.sortKey === right.sortKey
      ? left.stableId.localeCompare(right.stableId)
      : left.sortKey - right.sortKey
  ))
}

function upsertTransientOutboundItem(currentItems: TransientOutboundItem[], nextItem: TransientOutboundItem) {
  const currentItem = currentItems.find((item) => item.localDraftId === nextItem.localDraftId)
  const remainingItems = currentItems.filter((item) => item.localDraftId !== nextItem.localDraftId)

  return [
    ...remainingItems,
    {
      ...nextItem,
      createdAt: currentItem?.createdAt ?? nextItem.createdAt,
    },
  ]
}

function finalizeTransientOutboundAttempt(
  currentItems: TransientOutboundItem[],
  localDraftId: string,
  attemptRequestId: string,
  sendState: TransientOutboundSendState,
  failureDetails: {
    failureCode: string | null
    failureMessage: string | null
    retryable: boolean
  } = {
    failureCode: null,
    failureMessage: null,
    retryable: false,
  },
) {
  return currentItems.map((item) => {
    if (item.localDraftId !== localDraftId || item.attemptRequestId !== attemptRequestId) {
      return item
    }

    return {
      ...item,
      sendState,
      failureCode: failureDetails.failureCode,
      failureMessage: failureDetails.failureMessage,
      retryable: failureDetails.retryable,
    }
  })
}

function getErrorCode(error: unknown) {
  const maybeError = error as Error & { errorCode?: string | null }
  return typeof maybeError?.errorCode === 'string' && maybeError.errorCode.trim()
    ? maybeError.errorCode.trim()
    : null
}

function removeMergedTransientOutboundItem(currentItems: TransientOutboundItem[], message: ChatMessageItem) {
  const text = message.textContent?.trim()
  if (message.direction !== 'OUTBOUND' || !text || (message.senderRole !== 'AGENT' && message.senderRole !== 'AI')) {
    return currentItems
  }

  const matchedIndex = currentItems.findIndex((item) => (
    item.conversationKey === message.conversationKey
    && item.text === text
    && item.sendState !== 'failed'
  ))

  if (matchedIndex < 0) {
    return currentItems
  }

  return currentItems.filter((_, index) => index !== matchedIndex)
}

function toRealtimeConversation(conversation: InboxConversationResponse): InboxConversation {
  return {
    ...conversation,
    serviceMode: conversation.serviceMode.toLowerCase() as InboxConversation['serviceMode'],
  }
}

function selectConversationFromList(conversations: InboxConversation[], preferredConversationKey?: string | null) {
  if (!preferredConversationKey) {
    return conversations[0] ?? null
  }

  return conversations.find((conversation) => conversation.conversationKey === preferredConversationKey) ?? conversations[0] ?? null
}

function reconcileConversationList(
  conversations: InboxConversation[],
  updatedConversation: InboxConversation,
  filter: SessionFilterKey,
) {
  const filteredConversations = conversations.filter((conversation) => conversation.conversationKey !== updatedConversation.conversationKey)

  if (!matchesConversationFilter(updatedConversation, filter)) {
    return sortConversations(filteredConversations)
  }

  return sortConversations([...filteredConversations, updatedConversation])
}

function matchesConversationFilter(conversation: InboxConversation, filter: SessionFilterKey) {
  switch (filter) {
    case 'manual':
      return conversation.serviceMode === 'manual'
    case 'highIntent':
      return parseFlagList(conversation.intentFlagsJson).length > 0
    case 'highRisk':
      return parseFlagList(conversation.riskFlagsJson).length > 0
    case 'all':
    default:
      return true
  }
}

function upsertTimelineItems(currentItems: ChatMessageItem[], nextItem: ChatMessageItem) {
  const remainingItems = currentItems.filter((item) => item.id !== nextItem.id)
  return [...remainingItems, nextItem].sort((left, right) => (
    left.occurredAt === right.occurredAt
      ? left.id.localeCompare(right.id)
      : left.occurredAt - right.occurredAt
  ))
}

function sortConversations(conversations: InboxConversation[]) {
  return [...conversations].sort((a, b) => {
    if (a.pinned !== b.pinned) {
      return a.pinned ? -1 : 1
    }

    return b.lastMessageAt - a.lastMessageAt
  })
}

function parseFlagList(value: string | null) {
  if (!value) {
    return []
  }

  try {
    const parsed = JSON.parse(value)
    return Array.isArray(parsed) ? parsed : []
  }
  catch {
    return []
  }
}

function getConversationBadges(conversation: InboxConversation): Array<'manual' | 'highIntent' | 'highRisk'> {
  const badges: Array<'manual' | 'highIntent' | 'highRisk'> = []

  if (conversation.serviceMode === 'manual') {
    badges.push('manual')
  }
  if (parseFlagList(conversation.intentFlagsJson).length > 0) {
    badges.push('highIntent')
  }
  if (parseFlagList(conversation.riskFlagsJson).length > 0) {
    badges.push('highRisk')
  }

  return badges
}

function getAvatarLabel(conversation: InboxConversation) {
  return conversation.avatar?.trim() || conversation.title.trim().slice(0, 1) || '客'
}

function isAvatarUrl(avatar: string | null | undefined): boolean {
  const trimmed = avatar?.trim()
  return Boolean(trimmed && (trimmed.startsWith('http://') || trimmed.startsWith('https://')))
}

function formatConversationTime(timestamp: number) {
  if (!timestamp) {
    return '--:--'
  }

  return new Intl.DateTimeFormat('zh-CN', {
    hour: '2-digit',
    minute: '2-digit',
    hour12: false,
  }).format(timestamp)
}

function formatTimelineTime(timestamp: number) {
  if (!timestamp) {
    return '--:--'
  }

  return new Intl.DateTimeFormat('zh-CN', {
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    hour12: false,
  }).format(timestamp)
}

function getMessageText(message: ChatMessageItem) {
  if (message.textContent?.trim()) {
    return message.textContent.trim()
  }

  switch (message.messageType) {
    case 'IMAGE':
      return '图片消息暂不支持预览'
    case 'VIDEO':
      return '视频消息暂不支持预览'
    case 'VOICE':
      return '语音消息暂不支持预览'
    case 'LINK':
      return '链接消息暂不支持预览'
    case 'SYSTEM':
      return '系统消息'
    case 'RECALL':
      return '消息已撤回'
    default:
      return '暂不支持的消息类型'
  }
}

function getTimelineAlignment(senderRole: SenderRole) {
  switch (senderRole) {
    case 'CUSTOMER':
      return 'left'
    case 'SYSTEM':
      return 'center'
    case 'AI':
    case 'AGENT':
    default:
      return 'right'
  }
}

function toTimelineMessage(message: ChatMessageItem, customerAvatar: string) {
  const alignment = getTimelineAlignment(message.senderRole)

  return {
    alignment,
    sender: message.senderName?.trim() || getDefaultSenderName(message.senderRole),
    time: formatTimelineTime(message.occurredAt),
    content: getMessageText(message),
    avatarLabel: alignment === 'left'
      ? customerAvatar
      : getSenderAvatarLabel(message.senderRole),
  }
}

function toTransientTimelineMessage(item: TransientOutboundItem) {
  return {
    alignment: 'right' as const,
    sender: getDefaultSenderName('AGENT'),
    time: formatTimelineTime(item.createdAt),
    content: item.text,
    avatarLabel: getSenderAvatarLabel('AGENT'),
    bubbleClass: "relative border border-[#dedee4] bg-[#ebebef] text-foreground after:absolute after:right-[-5px] after:top-3 after:h-2.5 after:w-2.5 after:rotate-45 after:border-r after:border-t after:border-[#dedee4] after:bg-[#ebebef] after:content-['']",
    stateLabel: item.sendState === 'failed'
      ? item.retryable ? '发送失败' : '发送阻断'
      : item.sendState === 'sent'
        ? '已发送'
        : '发送中...'
  }
}

function getDefaultSenderName(senderRole: SenderRole) {
  switch (senderRole) {
    case 'CUSTOMER':
      return '客户'
    case 'AGENT':
      return '人工客服'
    case 'SYSTEM':
      return '系统'
    case 'AI':
    default:
      return 'AI'
  }
}

function getSenderAvatarLabel(senderRole: SenderRole) {
  switch (senderRole) {
    case 'AGENT':
      return '人'
    case 'SYSTEM':
      return '系'
    case 'AI':
    default:
      return 'AI'
  }
}

function resolveServiceModeErrorMessage(error: unknown) {
  const fallback = '服务模式切换失败，请稍后重试'
  const message = error instanceof Error ? error.message.trim() : ''

  if (!message) {
    return fallback
  }

  if (message.includes('维护')) {
    return '消息管理模块维护中，请稍后重试'
  }

  if (message.includes('503') || message.includes('恢复中')) {
    return '会话状态恢复中，请稍后重试'
  }

  if (message.includes('409') || message.includes('冲突') || message.includes('请刷新后重试') || message.includes('状态已变化')) {
    return '会话状态冲突，请刷新后重试'
  }

  return message
}


export default MessageManagementView
