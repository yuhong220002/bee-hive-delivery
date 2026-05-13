import { useState, useEffect } from 'react'
import {
  ChevronDown,
  ChevronUp,
  Circle,
  Loader2,
  Plus,
  Unlink,
  UserCheck,
} from 'lucide-react'
import Dialog from './Dialog'
import { getWecomAccounts, getWecomAccountConfig, updateWecomAccountConfig, unbindWecomAccount, type WecomAccount } from '@/lib/wecomService'
import { getAiPersonas, type AiPersona } from '@/lib/aiPersonaService'
import { listAiReplyStyles, type AiReplyStyle } from '@/lib/aiReplyStyleService'
import ReplyStyleSelector from './ReplyStyleSelector'

type AccountConfig = {
  personaId: string | null
  replyStyle: string | null
}

type WecomAccountListProps = {
  onBindClick?: () => void
  refreshTrigger?: number
}

function WecomAccountList({ onBindClick, refreshTrigger }: WecomAccountListProps) {
  const [accounts, setAccounts] = useState<WecomAccount[]>([])
  const [loading, setLoading] = useState(true)
  const [unbindDialogOpen, setUnbindDialogOpen] = useState(false)
  const [selectedAccount, setSelectedAccount] = useState<WecomAccount | null>(null)
  const [unbinding, setUnbinding] = useState(false)

  // Edit dialog state
  const [personaDialogOpen, setPersonaDialogOpen] = useState(false)
  const [editingPersonaId, setEditingPersonaId] = useState<string | null>(null)
  const [styleDialogOpen, setStyleDialogOpen] = useState(false)
  const [editingStyleCode, setEditingStyleCode] = useState<string | null>(null)

  // Per-account config state
  const [expandedAccountId, setExpandedAccountId] = useState<string | null>(null)
  const [accountConfigs, setAccountConfigs] = useState<Record<string, AccountConfig>>({})
  const [configLoading, setConfigLoading] = useState(false)

  // Persona & reply style lists
  const [personaList, setPersonaList] = useState<AiPersona[]>([])
  const [personaLoading, setPersonaLoading] = useState(true)
  const [replyStyleList, setReplyStyleList] = useState<AiReplyStyle[]>([])
  const [replyStyleLoading, setReplyStyleLoading] = useState(true)

  // Load persona list
  useEffect(() => {
    let cancelled = false
    const load = async () => {
      setPersonaLoading(true)
      try {
        const data = await getAiPersonas('SYS_PRESET')
        if (!cancelled) setPersonaList((data ?? []).filter((p) => p.status === 'ENABLED'))
      } catch { /* ignore */ }
      finally { if (!cancelled) setPersonaLoading(false) }
    }
    void load()
    return () => { cancelled = true }
  }, [])

  // Load reply style list
  useEffect(() => {
    let cancelled = false
    const load = async () => {
      setReplyStyleLoading(true)
      try {
        const data = await listAiReplyStyles('SYS_PRESET')
        if (!cancelled) setReplyStyleList((data ?? []).filter((s) => s.status === 'ENABLED'))
      } catch { /* ignore */ }
      finally { if (!cancelled) setReplyStyleLoading(false) }
    }
    void load()
    return () => { cancelled = true }
  }, [])

  const fetchAccounts = async () => {
    setLoading(true)
    try {
      const data = await getWecomAccounts()
      setAccounts(data)
    } catch {
      setAccounts([])
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    fetchAccounts()
  }, [refreshTrigger])

  // Load config when expanding an account
  useEffect(() => {
    if (!expandedAccountId) return
    let cancelled = false
    const loadConfig = async () => {
      setConfigLoading(true)
      try {
        const config = await getWecomAccountConfig(expandedAccountId)
        if (!cancelled) {
          setAccountConfigs((prev) => ({ ...prev, [expandedAccountId]: config }))
        }
      } catch {
        if (!cancelled) {
          setAccountConfigs((prev) => ({
            ...prev,
            [expandedAccountId]: { personaId: personaList[0]?.id ?? null, replyStyle: replyStyleList[0]?.styleCode ?? null },
          }))
        }
      } finally {
        if (!cancelled) setConfigLoading(false)
      }
    }
    void loadConfig()
    return () => { cancelled = true }
  }, [expandedAccountId])

  const handleConfigChange = async (accountId: string, updates: Partial<AccountConfig>) => {
    const prev = accountConfigs[accountId] ?? { personaId: null, replyStyle: null }
    const next = { ...prev, ...updates }
    setAccountConfigs((all) => ({ ...all, [accountId]: next }))
    try {
      await updateWecomAccountConfig(accountId, { personaId: next.personaId ?? undefined, replyStyle: next.replyStyle ?? undefined })
    } catch { /* optimistic, ignore */ }
  }

  const handleUnbindClick = (account: WecomAccount) => {
    setSelectedAccount(account)
    setUnbindDialogOpen(true)
  }

  const handleConfirmUnbind = async () => {
    if (!selectedAccount) return
    setUnbinding(true)
    try {
      await unbindWecomAccount(selectedAccount.id)
      setAccounts(accounts.filter((a) => a.id !== selectedAccount.id))
      setUnbindDialogOpen(false)
      setSelectedAccount(null)
    } catch {
      setUnbindDialogOpen(false)
    } finally {
      setUnbinding(false)
    }
  }

  return (
    <div className="space-y-3">
      {loading ? (
        <div className="flex items-center justify-center py-12">
          <Loader2 className="h-6 w-6 animate-spin text-primary" />
          <span className="ml-2 text-sm text-muted-foreground">加载中...</span>
        </div>
      ) : accounts.length === 0 ? (
        <div
          role="button"
          tabIndex={0}
          onClick={onBindClick}
          onKeyDown={(e) => { if (e.key === 'Enter' || e.key === ' ') onBindClick?.() }}
          className="flex cursor-pointer items-center gap-4 rounded-xl border-2 border-dashed border-border/80 bg-muted/10 px-5 py-4 transition hover:border-primary/40 hover:bg-muted/20"
        >
          <div className="flex h-12 w-12 shrink-0 items-center justify-center rounded-full bg-muted">
            <Plus className="h-6 w-6 text-muted-foreground" />
          </div>
          <div>
            <p className="text-sm font-semibold text-foreground">新增绑定</p>
            <p className="text-xs text-muted-foreground">绑定企业微信账号后可使用该账号接待客户</p>
          </div>
        </div>
      ) : (
        <div className="space-y-3">
          {accounts.map((account) => {
            const isExpanded = expandedAccountId === account.id
            const config = accountConfigs[account.id]

            return (
              <div
                key={account.id}
                className={`rounded-xl border bg-white transition ${
                  isExpanded ? 'border-primary ring-2 ring-primary/20' : 'border-border/80'
                }`}
              >
                {/* Account header row */}
                <div className="flex items-center justify-between px-5 py-4">
                  <div
                    role="button"
                    tabIndex={0}
                    onClick={() => setExpandedAccountId(isExpanded ? null : account.id)}
                    onKeyDown={(e) => { if (e.key === 'Enter' || e.key === ' ') setExpandedAccountId(isExpanded ? null : account.id) }}
                    className="flex cursor-pointer items-center gap-4 flex-1 min-w-0"
                  >
                    <div className="relative shrink-0">
                      {account.avatar ? (
                        <img src={account.avatar} alt={account.name} className="h-12 w-12 rounded-full object-cover" />
                      ) : (
                        <div className="flex h-12 w-12 items-center justify-center rounded-full bg-primary/10 text-primary">
                          <UserCheck className="h-6 w-6" />
                        </div>
                      )}
                      <Circle
                        className={`absolute -bottom-0.5 -right-0.5 h-4 w-4 fill-current ${
                          account.onlineStatus === 'online' ? 'text-success' : 'text-muted-foreground/40'
                        }`}
                      />
                    </div>
                    <div className="flex flex-col gap-0.5 min-w-0">
                      <div className="flex items-center gap-2">
                        <p className="text-sm font-semibold text-foreground">{account.name}</p>
                        <span className={`text-xs font-medium ${
                          account.onlineStatus === 'online' ? 'text-success' : 'text-muted-foreground'
                        }`}>
                          {account.onlineStatus === 'online' ? '在线' : '离线'}
                        </span>
                      </div>
                      {account.alias && <p className="text-xs text-muted-foreground">{account.alias}</p>}
                    </div>
                    {isExpanded ? (
                      <ChevronUp className="h-4 w-4 shrink-0 text-muted-foreground" />
                    ) : (
                      <ChevronDown className="h-4 w-4 shrink-0 text-muted-foreground" />
                    )}
                  </div>
                  <button
                    type="button"
                    onClick={() => handleUnbindClick(account)}
                    className="ml-3 flex items-center gap-1.5 rounded-md px-3 py-1.5 text-sm text-muted-foreground hover:bg-destructive/5 hover:text-destructive"
                  >
                    <Unlink className="h-4 w-4" />
                    解绑
                  </button>
                </div>

                {/* Expanded config section */}
                {isExpanded && (
                  <div className="border-t border-border/70 px-5 py-4 space-y-4">
                    {configLoading ? (
                      <div className="flex items-center justify-center py-4">
                        <Loader2 className="h-4 w-4 animate-spin text-primary" />
                        <span className="ml-2 text-xs text-muted-foreground">加载配置…</span>
                      </div>
                    ) : (
                      <>
                        {/* AI客服形象 */}
                        <div>
                          <div className="mb-2 flex items-center justify-between">
                            <p className="text-xs font-medium text-muted-foreground">AI客服形象</p>
                            {config?.personaId && (
                              <button type="button" onClick={() => { setEditingPersonaId(config.personaId); setPersonaDialogOpen(true) }} className="text-xs font-medium text-primary hover:text-primary/80">编辑</button>
                            )}
                          </div>
                          <div className="flex flex-wrap items-center gap-2">
                            {personaLoading ? (
                              <p className="text-xs text-muted-foreground">加载中…</p>
                            ) : personaList.length === 0 ? (
                              <p className="text-xs text-muted-foreground">暂无可用的 AI 客服形象</p>
                            ) : personaList.map((persona) => {
                              const isActive = config?.personaId === persona.id
                              return (
                                <button
                                  key={persona.id}
                                  type="button"
                                  onClick={() => handleConfigChange(account.id, { personaId: persona.id })}
                                  className={`shrink-0 rounded-lg border px-3 py-2 text-left transition ${
                                    isActive
                                      ? 'border-primary bg-brand-soft text-primary'
                                      : 'border-border/70 bg-white text-foreground hover:border-primary/50 hover:bg-muted/50'
                                  }`}
                                >
                                  <p className={`text-sm font-semibold ${isActive ? 'text-primary' : 'text-foreground'}`}>{persona.personaName}</p>
                                  {persona.description && (
                                    <p className={`mt-0.5 text-xs ${isActive ? 'text-primary/70' : 'text-muted-foreground'}`}>{persona.description}</p>
                                  )}
                                </button>
                              )
                            })}
                          </div>
                        </div>
                        {/* 回复风格 */}
                        <div>
                          <div className="mb-2 flex items-center justify-between">
                            <p className="text-xs font-medium text-muted-foreground">回复风格</p>
                            {config?.replyStyle && (
                              <button type="button" onClick={() => { setEditingStyleCode(config.replyStyle); setStyleDialogOpen(true) }} className="text-xs font-medium text-primary hover:text-primary/80">编辑</button>
                            )}
                          </div>
                          <ReplyStyleSelector
                            options={replyStyleList}
                            value={config?.replyStyle ?? null}
                            onChange={(value) => handleConfigChange(account.id, { replyStyle: value })}
                            loading={replyStyleLoading}
                            disabled={replyStyleList.length === 0}
                          />
                        </div>
                      </>
                    )}
                  </div>
                )}
              </div>
            )
          })}
        </div>
      )}

      {/* Persona Edit Dialog */}
      <Dialog
        open={personaDialogOpen}
        onClose={() => setPersonaDialogOpen(false)}
        title="编辑客服形象"
        footer={
          <>
            <button type="button" onClick={() => setPersonaDialogOpen(false)} className="rounded-md border border-border/70 bg-white px-4 py-2 text-sm font-medium text-foreground hover:bg-muted/50">取消</button>
            <button type="button" onClick={() => setPersonaDialogOpen(false)} className="rounded-md bg-primary px-4 py-2 text-sm font-medium text-primary-foreground hover:bg-primary/90">保存</button>
          </>
        }
      >
        {(() => {
          const active = personaList.find(p => p.id === editingPersonaId)
          if (!active) return <p className="text-sm text-muted-foreground">未选择形象</p>
          return (
            <div className="space-y-3">
              <div>
                <label className="mb-1 block text-sm font-medium text-foreground">标题</label>
                <input type="text" defaultValue={active.personaName} className="w-full rounded-md border border-border/70 bg-white px-3 py-2 text-sm text-foreground focus:border-primary focus:outline-none focus:ring-1 focus:ring-primary" />
              </div>
              <div>
                <label className="mb-1 block text-sm font-medium text-foreground">描述</label>
                <input type="text" defaultValue={active.description ?? ''} placeholder="简短描述该形象特点" className="w-full rounded-md border border-border/70 bg-white px-3 py-2 text-sm text-foreground placeholder:text-muted-foreground focus:border-primary focus:outline-none focus:ring-1 focus:ring-primary" />
              </div>
              <div>
                <label className="mb-1 block text-sm font-medium text-foreground">设定</label>
                <textarea rows={5} defaultValue={active.systemPrompt ?? ''} placeholder="描述该形象的对话风格、人设、语气等设定" className="w-full resize-y rounded-md border border-border/70 bg-white px-3 py-2 text-sm text-foreground placeholder:text-muted-foreground focus:border-primary focus:outline-none focus:ring-1 focus:ring-primary" />
              </div>
            </div>
          )
        })()}
      </Dialog>

      {/* Reply Style Edit Dialog */}
      <Dialog
        open={styleDialogOpen}
        onClose={() => setStyleDialogOpen(false)}
        title="编辑回复风格"
        footer={
          <>
            <button type="button" onClick={() => setStyleDialogOpen(false)} className="rounded-md border border-border/70 bg-white px-4 py-2 text-sm font-medium text-foreground hover:bg-muted/50">取消</button>
            <button type="button" onClick={() => setStyleDialogOpen(false)} className="rounded-md bg-primary px-4 py-2 text-sm font-medium text-primary-foreground hover:bg-primary/90">保存</button>
          </>
        }
      >
        {(() => {
          const active = replyStyleList.find(s => s.styleCode === editingStyleCode)
          if (!active) return <p className="text-sm text-muted-foreground">未选择回复风格</p>
          return (
            <div className="space-y-3">
              <div>
                <label className="mb-1 block text-sm font-medium text-foreground">风格名称</label>
                <input type="text" defaultValue={active.styleName} className="w-full rounded-md border border-border/70 bg-white px-3 py-2 text-sm text-foreground focus:border-primary focus:outline-none focus:ring-1 focus:ring-primary" />
              </div>
              <div>
                <label className="mb-1 block text-sm font-medium text-foreground">描述</label>
                <input type="text" defaultValue={active.description ?? ''} placeholder="简短描述该风格特点" className="w-full rounded-md border border-border/70 bg-white px-3 py-2 text-sm text-foreground placeholder:text-muted-foreground focus:border-primary focus:outline-none focus:ring-1 focus:ring-primary" />
              </div>
              <div>
                <label className="mb-1 block text-sm font-medium text-foreground">风格 Prompt</label>
                <textarea rows={5} defaultValue={active.stylePrompt ?? ''} placeholder="定义回复的语气、措辞风格、表达方式等" className="w-full resize-y rounded-md border border-border/70 bg-white px-3 py-2 text-sm text-foreground placeholder:text-muted-foreground focus:border-primary focus:outline-none focus:ring-1 focus:ring-primary" />
              </div>
            </div>
          )
        })()}
      </Dialog>

      {/* Unbind Confirmation Dialog */}
      <Dialog
        open={unbindDialogOpen}
        onClose={() => setUnbindDialogOpen(false)}
        title="确认解绑"
        footer={
          <>
            <button
              type="button"
              onClick={() => setUnbindDialogOpen(false)}
              disabled={unbinding}
              className="rounded-md border border-border/70 bg-white px-4 py-2 text-sm font-medium text-foreground hover:bg-muted/50 disabled:opacity-50"
            >
              取消
            </button>
            <button
              type="button"
              onClick={handleConfirmUnbind}
              disabled={unbinding}
              className="rounded-md bg-destructive px-4 py-2 text-sm font-medium text-destructive-foreground hover:bg-destructive/90 disabled:opacity-50"
            >
              {unbinding ? (
                <>
                  <Loader2 className="mr-1 inline h-4 w-4 animate-spin" />
                  解绑中...
                </>
              ) : (
                '确认解绑'
              )}
            </button>
          </>
        }
      >
        <div className="space-y-3">
          <p className="text-sm text-muted-foreground">
            确定要解绑企业微信账号{' '}
            <span className="font-semibold text-foreground">{selectedAccount?.name}</span> 吗？
          </p>
          <div className="rounded-lg bg-destructive/5 p-3">
            <p className="text-xs text-destructive">
              解绑后，该账号将无法继续接待客户，相关会话数据将保留。
            </p>
          </div>
        </div>
      </Dialog>
    </div>
  )
}

export default WecomAccountList
