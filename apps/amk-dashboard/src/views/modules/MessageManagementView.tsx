import type { ReactNode } from 'react'
import { useMemo, useState } from 'react'
import { Bot, Mic, MoreHorizontal, Paperclip, Phone, Plus, Search, Smile, Sparkles, Tags, UserCircle2 } from 'lucide-react'
import { CHAT_SESSIONS } from '@/data/dashboard'
import type { ServiceMode, SessionFilterKey } from '@/types/dashboard'

const FILTER_TABS: Array<{ key: SessionFilterKey; label: string }> = [
  { key: 'all', label: '全部' },
  { key: 'manual', label: '转人工' },
  { key: 'highIntent', label: '高意愿' },
  { key: 'highRisk', label: '高风险' },
]

function MessageManagementView() {
  const [selectedId, setSelectedId] = useState(CHAT_SESSIONS[0].id)
  const [modeOverrides, setModeOverrides] = useState<Record<string, ServiceMode>>({})
  const [activeFilter, setActiveFilter] = useState<SessionFilterKey>('all')

  const sessionCounters = useMemo(
    () => ({
      all: CHAT_SESSIONS.length,
      manual: CHAT_SESSIONS.filter((session) => (modeOverrides[session.id] ?? session.serviceMode) === 'manual').length,
      highIntent: CHAT_SESSIONS.filter((session) => session.badges.includes('highIntent')).length,
      highRisk: CHAT_SESSIONS.filter((session) => session.badges.includes('highRisk')).length,
    }),
    [modeOverrides]
  )

  const sessions = useMemo(
    () =>
      [...CHAT_SESSIONS]
        .filter((session) => {
          if (activeFilter === 'all') return true
          if (activeFilter === 'manual') return (modeOverrides[session.id] ?? session.serviceMode) === 'manual'
          return session.badges.includes(activeFilter)
        })
        .sort((a, b) => {
        const aMode = modeOverrides[a.id] ?? a.serviceMode
        const bMode = modeOverrides[b.id] ?? b.serviceMode

        if (aMode !== bMode) return aMode === 'manual' ? -1 : 1
        if ((a.pinned ?? false) !== (b.pinned ?? false)) return a.pinned ? -1 : 1
        return 0
        }),
    [activeFilter, modeOverrides]
  )

  const activeSession = sessions.find((session) => session.id === selectedId) ?? sessions[0] ?? CHAT_SESSIONS[0]
  const activeMode = modeOverrides[activeSession.id] ?? activeSession.serviceMode

  const handleModeToggle = (checked: boolean) => {
    setModeOverrides((current) => ({
      ...current,
      [activeSession.id]: checked ? 'ai' : 'manual',
    }))
  }

  const handleFilterChange = (filter: SessionFilterKey) => {
    setActiveFilter(filter)

    const nextSessions = [...CHAT_SESSIONS]
      .filter((session) => {
        if (filter === 'all') return true
        if (filter === 'manual') return (modeOverrides[session.id] ?? session.serviceMode) === 'manual'
        return session.badges.includes(filter)
      })
      .sort((a, b) => {
        const aMode = modeOverrides[a.id] ?? a.serviceMode
        const bMode = modeOverrides[b.id] ?? b.serviceMode

        if (aMode !== bMode) return aMode === 'manual' ? -1 : 1
        if ((a.pinned ?? false) !== (b.pinned ?? false)) return a.pinned ? -1 : 1
        return 0
      })

    if (!nextSessions.some((session) => session.id === selectedId) && nextSessions[0]) {
      setSelectedId(nextSessions[0].id)
    }
  }

  return (
    <section className="flex h-full min-h-0 overflow-hidden border border-border/70 bg-white shadow-card">
      <aside className="flex h-full w-[248px] shrink-0 flex-col border-r border-border/70">
        <div className="border-b border-border/70 px-3 py-2.5">
          <div className="flex items-center gap-2 rounded-md bg-muted px-2.5 py-2">
            <Search className="h-3.5 w-3.5 text-muted-foreground" />
            <span className="dashboard-subtitle flex-1">搜索客户、群聊或关键词</span>
            <button type="button" className="flex h-6 w-6 items-center justify-center rounded-full bg-white text-muted-foreground shadow-sm">
              <Plus className="h-3.5 w-3.5" />
            </button>
          </div>
        </div>

        <div className="border-b border-border/70 px-2 py-1.5">
          <div className="grid grid-cols-4 gap-1">
            {FILTER_TABS.map((tab) => {
              const active = activeFilter === tab.key
              return (
                <button
                  key={tab.key}
                  type="button"
                  onClick={() => handleFilterChange(tab.key)}
                  className={`rounded-md px-1.5 py-1.5 text-left transition ${
                    active ? 'bg-brand-soft text-primary' : 'hover:bg-muted/70'
                  }`}
                >
                  <p className={`text-[10px] font-semibold ${active ? 'text-primary' : 'text-muted-foreground'}`}>{tab.label}</p>
                  <span className={`mt-1 inline-flex min-w-[22px] items-center justify-center rounded-full px-1.5 py-0.5 text-[10px] font-semibold ${
                    active ? 'bg-white text-primary shadow-sm' : 'bg-muted-foreground/12 text-muted-foreground'
                  }`}>
                    {sessionCounters[tab.key]}
                  </span>
                </button>
              )
            })}
          </div>
        </div>

        <div className="min-h-0 flex-1 overflow-auto">
          {sessions.map((session) => {
            const sessionMode = modeOverrides[session.id] ?? session.serviceMode
            const active = session.id === activeSession.id

            return (
              <button
                key={session.id}
                type="button"
                onClick={() => setSelectedId(session.id)}
                className={`flex w-full items-start gap-2.5 border-b border-l-2 border-border/60 px-2.5 py-2.5 text-left transition ${
                  active ? 'border-l-primary bg-muted/40' : 'border-l-transparent hover:bg-muted/55'
                }`}
              >
                <div className={`flex h-10 w-10 shrink-0 items-center justify-center overflow-hidden rounded-md border border-border/60 text-[13px] font-semibold ${sessionMode === 'manual' ? 'bg-primary/10 text-primary' : 'bg-muted text-foreground'}`}>
                  {session.customerAvatar}
                </div>
                <div className="min-w-0 flex-1">
                  <div className="flex items-center justify-between gap-2">
                    <p className="truncate text-[12px] font-semibold leading-4 text-foreground">{session.title}</p>
                    <span className="shrink-0 text-[10px] text-muted-foreground">{session.time}</span>
                  </div>
                  <div className="mt-1 flex flex-wrap items-center gap-1">
                    <span className={`rounded-full px-1.5 py-0.5 text-[9px] font-semibold ${
                      sessionMode === 'manual' ? 'bg-primary/14 text-primary ring-1 ring-primary/10' : 'bg-success/14 text-success ring-1 ring-success/10'
                    }`}>
                      {sessionMode === 'manual' ? '转人工' : 'AI接待'}
                    </span>
                    {session.badges.includes('highIntent') ? <Badge tone="success" label="高意愿" /> : null}
                    {session.badges.includes('highRisk') ? <Badge tone="warning" label="高风险" /> : null}
                    {session.unread ? <span className="rounded-full bg-destructive px-1.5 py-0.5 text-[9px] font-semibold text-white">{session.unread}</span> : null}
                  </div>
                  <p className="mt-0.5 truncate text-[12px] leading-4 text-muted-foreground">{session.subtitle}</p>
                </div>
              </button>
            )
          })}
        </div>
      </aside>

      <section className="flex min-w-0 flex-1 border-r border-border/70">
        <div className="flex min-w-0 flex-1 flex-col overflow-hidden">
        <div className="flex items-center justify-between border-b border-border/70 px-4 py-2.5">
          <div>
            <div className="flex items-center gap-2">
              <h2 className="text-base font-semibold text-foreground">{activeSession.title}</h2>
              <span className="rounded-full bg-muted px-2 py-0.5 text-[11px] font-medium text-muted-foreground">{activeSession.unread ?? activeSession.messages.length}</span>
            </div>
            <p className="dashboard-subtitle mt-1">{activeSession.customerProfile.intent}</p>
          </div>
          <div className="flex items-center gap-2 text-muted-foreground">
            <button type="button" className="flex h-8 w-8 items-center justify-center rounded-full hover:bg-muted">
              <Phone className="h-4 w-4" />
            </button>
            <button type="button" className="flex h-8 w-8 items-center justify-center rounded-full hover:bg-muted">
              <MoreHorizontal className="h-4 w-4" />
            </button>
          </div>
        </div>

        <div className="min-h-0 flex-1 space-y-3 overflow-auto bg-[#f7f7f8] px-4 py-3">
          {activeSession.messages.map((message) => {
            const fromCustomer = message.role === 'customer'
            const bubbleClass = fromCustomer
              ? 'relative border border-border/70 bg-white text-foreground after:absolute after:left-[-5px] after:top-3 after:h-2.5 after:w-2.5 after:rotate-45 after:border-b after:border-l after:border-border/70 after:bg-white after:content-[\'\']'
              : 'relative border border-[#dedee4] bg-[#ebebef] text-foreground after:absolute after:right-[-5px] after:top-3 after:h-2.5 after:w-2.5 after:rotate-45 after:border-r after:border-t after:border-[#dedee4] after:bg-[#ebebef] after:content-[\'\']'

            return (
              <div key={message.id} className={`flex ${fromCustomer ? 'justify-start' : 'justify-end'}`}>
                <div className={`flex max-w-[84%] gap-2 ${fromCustomer ? 'items-start' : 'flex-row-reverse items-start'}`}>
                  <div className={`flex h-8 w-8 shrink-0 items-center justify-center overflow-hidden rounded-md ${fromCustomer ? 'bg-white' : 'bg-[#dfe3ea] text-foreground'}`}>
                    <span className="text-[12px] font-semibold text-muted-foreground">
                      {fromCustomer ? activeSession.customerAvatar : 'AI'}
                    </span>
                  </div>
                  <div className={`min-w-0 ${fromCustomer ? '' : 'items-end'} flex flex-col`}>
                    <div className={`mb-1 flex items-center gap-2 ${fromCustomer ? 'justify-start' : 'justify-end'}`}>
                      <span className="text-[11px] font-medium text-muted-foreground">{message.sender}</span>
                      <span className="text-[11px] text-muted-foreground">{message.time}</span>
                    </div>
                    <div className={`rounded-[10px] px-3.5 py-2 shadow-sm ${bubbleClass}`}>
                      {message.type === 'text' ? (
                        <p className="text-[15px] leading-7">{message.content}</p>
                      ) : (
                        <div className="space-y-3">
                          <div className={`flex h-[190px] items-center justify-center rounded-lg ${fromCustomer ? 'bg-muted' : 'bg-white/70'}`}>
                            <span className="text-sm font-medium">{message.type === 'image' ? '图片内容预览' : '视频卡片预览'}</span>
                          </div>
                          <div>
                            <p className="text-sm font-semibold">{message.content}</p>
                            {message.meta ? <p className="mt-1 text-xs text-muted-foreground">{message.meta}</p> : null}
                          </div>
                        </div>
                      )}
                    </div>
                  </div>
                </div>
              </div>
            )
          })}
        </div>

        <div className="shrink-0 border-t border-border/70 bg-white px-4 py-2.5">
          <div className="mb-2 flex items-center justify-between rounded-lg border border-border/70 bg-muted/40 px-3 py-2">
            <div className="flex items-center gap-3">
              <div className={`flex h-8 w-8 items-center justify-center rounded-full ${activeMode === 'ai' ? 'bg-success/12 text-success' : 'bg-primary/12 text-primary'}`}>
                {activeMode === 'ai' ? <Bot className="h-4 w-4" /> : <UserCircle2 className="h-4 w-4" />}
              </div>
              <div>
                <p className="text-sm font-semibold text-foreground">{activeMode === 'ai' ? 'AI 接管中' : '人工接管'}</p>
                <p className="text-[11px] text-muted-foreground">关闭后将由人工客服优先接待，并在左侧会话列表置顶。</p>
              </div>
            </div>
            <button
              type="button"
              role="switch"
              aria-checked={activeMode === 'ai'}
              onClick={() => handleModeToggle(activeMode !== 'ai')}
              className={`relative h-8 w-14 rounded-full transition ${activeMode === 'ai' ? 'bg-success' : 'bg-primary'}`}
            >
              <span className={`absolute top-1 h-6 w-6 rounded-full bg-white transition ${activeMode === 'ai' ? 'left-7' : 'left-1'}`} />
            </button>
          </div>

          <div className="min-h-[80px] rounded-lg border border-border/70 bg-muted/20 px-3 py-2">
            <div className="flex items-center gap-2 text-muted-foreground">
              <button type="button" className="flex h-8 w-8 items-center justify-center rounded-full hover:bg-muted">
                <Smile className="h-4 w-4" />
              </button>
              <button type="button" className="flex h-8 w-8 items-center justify-center rounded-full hover:bg-muted">
                <Paperclip className="h-4 w-4" />
              </button>
              <button type="button" className="flex h-8 w-8 items-center justify-center rounded-full hover:bg-muted">
                <Mic className="h-4 w-4" />
              </button>
              <span className="ml-1 text-sm text-muted-foreground">输入回复内容，或让 AI 继续完成机构咨询和订单问题沟通...</span>
            </div>
          </div>
        </div>
        </div>
      </section>

      <aside className="flex h-full w-[244px] shrink-0 flex-col overflow-auto">
        <section className="border-b border-border/70 p-3">
          <div className="mb-2.5 flex items-center justify-between gap-2">
            <div>
              <p className="text-sm font-semibold text-foreground">{activeSession.customerProfile.name}</p>
              <p className="mt-1 text-[11px] text-muted-foreground">{activeSession.customerProfile.level} · {activeSession.customerProfile.city}</p>
            </div>
            <span className="rounded-full bg-brand-soft px-2 py-0.5 text-[10px] font-semibold text-primary">{activeSession.customerProfile.status}</span>
          </div>

          <div className="space-y-2.5">
            <InfoBlock icon={<Tags className="h-4 w-4" />} title="客户信息">
              <InfoRow label="标签" value={activeSession.customerProfile.tags.join(' / ')} />
              <InfoRow label="状态" value={activeSession.customerProfile.status} />
              <InfoRow label="心情" value={activeSession.customerProfile.mood} />
              <InfoRow label="意图" value={activeSession.customerProfile.intent} />
              <InfoRow label="阶段" value={activeSession.customerProfile.stage} />
            </InfoBlock>

            <InfoBlock icon={<Sparkles className="h-4 w-4" />} title="订单信息">
              <InfoRow label="推荐商品" value={activeSession.orderProfile.recommended.join(' / ')} />
              <InfoRow label="已购商品" value={activeSession.orderProfile.purchased.join(' / ') || '暂无'} />
              <InfoRow label="意向商品" value={activeSession.orderProfile.intended.join(' / ')} />
            </InfoBlock>
          </div>
        </section>

        <section className="p-3">
          <p className="text-sm font-semibold text-foreground">接待提示</p>
          <div className="mt-2.5 space-y-2.5">
            <HintCard title="优先动作" description="当前咨询更偏活动支持和机构沟通，建议优先发送医生沟通版话术和活动执行说明。" />
            <HintCard title="AI 建议" description="若 2 分钟内未得到回应，可自动补发一条“是否需要订单或活动支持资料”的追问话术。" />
          </div>
        </section>
      </aside>
    </section>
  )
}

function InfoBlock({ icon, title, children }: { icon: ReactNode; title: string; children: ReactNode }) {
  return (
    <div className="rounded-md border border-border/70 bg-muted/30 p-2.5">
      <div className="mb-2 flex items-center gap-1.5">
        <div className="flex h-6 w-6 items-center justify-center rounded-md bg-white text-primary shadow-sm">{icon}</div>
        <p className="text-[13px] font-semibold text-foreground">{title}</p>
      </div>
      <div className="space-y-2">{children}</div>
    </div>
  )
}

function InfoRow({ label, value }: { label: string; value: string }) {
  return (
    <div className="flex flex-col gap-0.5">
      <span className="text-[11px] uppercase tracking-[0.12em] text-muted-foreground">{label}</span>
      <span className="text-sm leading-5 text-foreground">{value}</span>
    </div>
  )
}

function HintCard({ title, description }: { title: string; description: string }) {
  return (
    <div className="rounded-md border border-border/70 bg-muted/30 p-2.5">
      <p className="text-[13px] font-semibold text-foreground">{title}</p>
      <p className="mt-1 text-[12px] leading-5 text-muted-foreground">{description}</p>
    </div>
  )
}

function Badge({ tone, label }: { tone: 'success' | 'warning'; label: string }) {
  return (
    <div
      className={`rounded-full px-1.5 py-0.5 text-[9px] font-semibold ${
        tone === 'success'
          ? 'bg-success/14 text-success ring-1 ring-success/10'
          : 'bg-warning/22 text-warning-foreground ring-1 ring-warning/15'
      }`}
    >
      {label}
    </div>
  )
}

export default MessageManagementView
