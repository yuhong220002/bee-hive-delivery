import { useCallback, useEffect, useMemo, useState } from 'react'
import { Key, LoaderCircle, Plus, RefreshCw, Shield, ShieldOff } from 'lucide-react'
import {
  type ProviderAuthSummary,
  type ProviderInfo,
  ProviderAuthRequestError,
  createProviderAuth,
  listProviderAuths,
  listProviders,
  updateProviderAuth,
  updateProviderAuthStatus,
} from '@/lib/providerAuthService'
import {
  ModelsDevSyncRequestError,
  type ModelsDevSyncStatus,
  type ModelsDevSyncSummary,
  executeModelsDevSync,
  getModelsDevSyncStatus,
} from '@/lib/modelsDevSyncService'

const STATUS_FIELDS: Array<{ key: keyof ModelsDevSyncStatus; label: string }> = [
  { key: 'lastStatus', label: 'lastStatus' },
  { key: 'lastExecutedAt', label: 'lastExecutedAt' },
  { key: 'lastEtag', label: 'lastEtag' },
]

const SUMMARY_FIELDS: Array<{ key: keyof ModelsDevSyncSummary; label: string }> = [
  { key: 'providersAdded', label: 'providersAdded' },
  { key: 'providersUpdated', label: 'providersUpdated' },
  { key: 'providersMissingFromUpstream', label: 'providersMissingFromUpstream' },
  { key: 'providersSkippedManual', label: 'providersSkippedManual' },
  { key: 'modelsAdded', label: 'modelsAdded' },
  { key: 'modelsUpdated', label: 'modelsUpdated' },
  { key: 'modelsMissingFromUpstream', label: 'modelsMissingFromUpstream' },
  { key: 'modelsSkippedManual', label: 'modelsSkippedManual' },
  { key: 'status', label: 'status' },
  { key: 'executedAt', label: 'executedAt' },
  { key: 'durationMs', label: 'durationMs' },
  { key: 'message', label: 'message' },
]

function getErrorMessage(error: unknown) {
  if (error instanceof ModelsDevSyncRequestError) {
    if (error.status === 403) {
      return '只有 system tenant 超级管理员可执行模型同步。'
    }

    if (error.status === 409) {
      return '同步正在进行中，请稍后再试。'
    }

    if (error.status >= 500) {
      return error.message || '模型同步服务暂时不可用，请稍后重试。'
    }
  }

  return error instanceof Error ? error.message : '模型同步服务暂时不可用，请稍后重试。'
}

function getAuthErrorMessage(error: unknown) {
  if (error instanceof ProviderAuthRequestError) {
    if (error.status === 403) return '只有 system tenant 可管理 Provider 验证信息。'
    if (error.status === 409) return '该 Provider 已存在验证信息。'
    if (error.status >= 500) return error.message || '服务暂时不可用，请稍后重试。'
  }
  return error instanceof Error ? error.message : '服务暂时不可用，请稍后重试。'
}

function renderValue(value: string | number | null) {
  if (value === null || value === '') {
    return '—'
  }

  if (typeof value === 'number') {
    return value.toLocaleString('zh-CN')
  }

  return value
}

function KeyValueGrid({ items }: { items: Array<{ label: string; value: string | number | null }> }) {
  return (
    <dl className="grid gap-3 sm:grid-cols-2 xl:grid-cols-3">
      {items.map((item) => (
        <div key={item.label} className="rounded-xl border border-border/70 bg-muted/20 p-4">
          <dt className="text-xs font-medium text-muted-foreground">{item.label}</dt>
          <dd className="mt-2 break-all text-sm font-semibold text-foreground">{renderValue(item.value)}</dd>
        </div>
      ))}
    </dl>
  )
}

function InternalModelSyncView() {
  const [status, setStatus] = useState<ModelsDevSyncStatus | null>(null)
  const [summary, setSummary] = useState<ModelsDevSyncSummary | null>(null)
  const [loading, setLoading] = useState(true)
  const [syncing, setSyncing] = useState(false)
  const [statusErrorMessage, setStatusErrorMessage] = useState<string | null>(null)
  const [actionErrorMessage, setActionErrorMessage] = useState<string | null>(null)
  const [auths, setAuths] = useState<ProviderAuthSummary[]>([])
  const [allProviders, setAllProviders] = useState<ProviderInfo[]>([])
  const [authLoading, setAuthLoading] = useState(false)
  const [authErrorMessage, setAuthErrorMessage] = useState<string | null>(null)
  const [showAddForm, setShowAddForm] = useState(false)
  const [addForm, setAddForm] = useState({ providerCode: '', key: '', description: '' })
  const [adding, setAdding] = useState(false)
  const [updatingId, setUpdatingId] = useState<string | null>(null)
  const [updateForm, setUpdateForm] = useState({ key: '', description: '' })
  const [submittingUpdate, setSubmittingUpdate] = useState(false)

  const activeErrorMessage = actionErrorMessage ?? statusErrorMessage

  const loadStatus = useCallback(async () => {
    setLoading(true)
    setStatusErrorMessage(null)

    try {
      const nextStatus = await getModelsDevSyncStatus()
      setStatus(nextStatus)
    } catch (error) {
      setStatus(null)
      setStatusErrorMessage(getErrorMessage(error))
    } finally {
      setLoading(false)
    }
  }, [])

  const loadAuthsAndProviders = useCallback(async () => {
    setAuthLoading(true)
    setAuthErrorMessage(null)
    try {
      const [authData, providerData] = await Promise.all([listProviderAuths(), listProviders()])
      setAuths(authData)
      setAllProviders(providerData)
    } catch (error) {
      setAuths([])
      setAllProviders([])
      setAuthErrorMessage(getAuthErrorMessage(error))
    } finally {
      setAuthLoading(false)
    }
  }, [])

  useEffect(() => {
    void loadStatus()
  }, [loadStatus])

  useEffect(() => {
    void loadAuthsAndProviders()
  }, [loadAuthsAndProviders])

  const statusItems = useMemo(() => {
    if (!status?.lastExecutedAt) {
      return []
    }

    return STATUS_FIELDS.map((field) => ({
      label: field.label,
      value: status[field.key],
    }))
  }, [status])

  const summaryItems = useMemo(() => {
    if (!summary) {
      return []
    }

    return SUMMARY_FIELDS.map((field) => ({
      label: field.label,
      value: summary[field.key],
    }))
  }, [summary])

  const unconfiguredProviders = useMemo(() => {
    const configuredCodes = new Set(auths.map((a) => a.providerCode))
    return allProviders.filter((p) => !configuredCodes.has(p.providerCode))
  }, [auths, allProviders])

  const handleAddSubmit = async () => {
    if (!addForm.providerCode || !addForm.key) return
    setAdding(true)
    setAuthErrorMessage(null)
    try {
      await createProviderAuth(addForm.providerCode, addForm.key, addForm.description || undefined)
      setAddForm({ providerCode: '', key: '', description: '' })
      setShowAddForm(false)
      await loadAuthsAndProviders()
    } catch (error) {
      setAuthErrorMessage(getAuthErrorMessage(error))
    } finally {
      setAdding(false)
    }
  }

  const handleUpdateSubmit = async () => {
    if (!updatingId || !updateForm.key) return
    setSubmittingUpdate(true)
    setAuthErrorMessage(null)
    try {
      await updateProviderAuth(updatingId, updateForm.key, updateForm.description || undefined)
      setUpdatingId(null)
      setUpdateForm({ key: '', description: '' })
      await loadAuthsAndProviders()
    } catch (error) {
      setAuthErrorMessage(getAuthErrorMessage(error))
    } finally {
      setSubmittingUpdate(false)
    }
  }

  const handleToggleStatus = async (auth: ProviderAuthSummary) => {
    setAuthErrorMessage(null)
    try {
      const newStatus = auth.status === 'ENABLED' ? 'DISABLED' : 'ENABLED'
      await updateProviderAuthStatus(auth.id, newStatus)
      await loadAuthsAndProviders()
    } catch (error) {
      setAuthErrorMessage(getAuthErrorMessage(error))
    }
  }

  const handleExecute = async () => {
    setSyncing(true)
    setActionErrorMessage(null)

    try {
      const nextSummary = await executeModelsDevSync()
      setSummary(nextSummary)
      await loadStatus()
    } catch (error) {
      setActionErrorMessage(getErrorMessage(error))
    } finally {
      setSyncing(false)
    }
  }

  return (
    <div className="space-y-6">
      <section className="rounded-2xl border border-border/80 bg-white p-6 shadow-sm">
        <div className="flex flex-col gap-4 lg:flex-row lg:items-start lg:justify-between">
          <div className="space-y-2">
            <div className="inline-flex items-center gap-2 rounded-full bg-brand-soft px-3 py-1 text-xs font-medium text-primary">
              <RefreshCw className="h-3.5 w-3.5" />
              内部页面
            </div>
            <div>
              <h1 className="text-2xl font-semibold text-foreground">模型同步</h1>
              <p className="mt-1 text-sm text-muted-foreground">
                手动触发 Models.dev 元数据同步，并查看最近一次执行状态与聚合 summary。
              </p>
            </div>
          </div>

          <button
            type="button"
            onClick={() => {
              void handleExecute()
            }}
            disabled={syncing}
            className="inline-flex items-center justify-center gap-2 rounded-lg bg-primary px-4 py-2 text-sm font-medium text-primary-foreground transition hover:opacity-95 disabled:cursor-not-allowed disabled:opacity-60"
          >
            {syncing ? <LoaderCircle className="h-4 w-4 animate-spin" /> : <RefreshCw className="h-4 w-4" />}
            立即同步
          </button>
        </div>

        {activeErrorMessage ? (
          <div role="alert" className="mt-4 rounded-xl border border-destructive/30 bg-destructive/5 px-4 py-3 text-sm text-destructive">
            {activeErrorMessage}
          </div>
        ) : null}
      </section>

      <section className="rounded-2xl border border-border/80 bg-white p-6 shadow-sm">
        <div className="mb-4">
          <h2 className="text-lg font-semibold text-foreground">最近一次同步状态</h2>
          <p className="mt-1 text-sm text-muted-foreground">页面 mount 时会读取 `/api/v1/ai/external-sync/status`。</p>
        </div>

        {loading ? (
          <div className="flex min-h-40 items-center justify-center gap-2 rounded-xl border border-dashed border-border/80 bg-muted/10 text-sm text-muted-foreground">
            <LoaderCircle className="h-4 w-4 animate-spin" />
            正在加载同步状态...
          </div>
        ) : statusErrorMessage && statusItems.length === 0 ? (
          <div className="rounded-xl border border-dashed border-border/80 bg-muted/10 px-4 py-10 text-center text-sm text-muted-foreground">
            暂无法获取最近一次同步状态。
          </div>
        ) : statusItems.length === 0 ? (
          <div className="rounded-xl border border-dashed border-border/80 bg-muted/10 px-4 py-10 text-center text-sm text-muted-foreground">
            暂无历史同步记录
          </div>
        ) : (
          <KeyValueGrid items={statusItems} />
        )}
      </section>

      <section className="rounded-2xl border border-border/80 bg-white p-6 shadow-sm">
        <div className="mb-4">
          <h2 className="text-lg font-semibold text-foreground">最近一次执行 summary</h2>
          <p className="mt-1 text-sm text-muted-foreground">
            点击“立即同步”后展示 `/api/v1/ai/external-sync/execute` 返回的聚合结果，不展示逐模型明细。
          </p>
        </div>

        {summaryItems.length === 0 ? (
          <div className="rounded-xl border border-dashed border-border/80 bg-muted/10 px-4 py-10 text-center text-sm text-muted-foreground">
            暂无执行 summary，请先手动触发一次同步。
          </div>
        ) : (
          <KeyValueGrid items={summaryItems} />
        )}
      </section>

      <section className="rounded-2xl border border-border/80 bg-white p-6 shadow-sm">
        <div className="mb-4 flex flex-col gap-4 lg:flex-row lg:items-start lg:justify-between">
          <div className="space-y-2">
            <div className="inline-flex items-center gap-2 rounded-full bg-brand-soft px-3 py-1 text-xs font-medium text-primary">
              <Key className="h-3.5 w-3.5" />
              验证信息
            </div>
            <div>
              <h2 className="text-lg font-semibold text-foreground">Provider 验证信息管理</h2>
              <p className="mt-1 text-sm text-muted-foreground">
                管理各 AI Provider 的 API Key 验证信息。Key 仅显示后四位，新增或更新后自动刷新内存缓存。
              </p>
            </div>
          </div>
          <button
            type="button"
            onClick={() => {
              setShowAddForm(true)
              setAuthErrorMessage(null)
            }}
            disabled={showAddForm || authLoading}
            className="inline-flex items-center justify-center gap-2 rounded-lg bg-primary px-4 py-2 text-sm font-medium text-primary-foreground transition hover:opacity-95 disabled:cursor-not-allowed disabled:opacity-60"
          >
            <Plus className="h-4 w-4" />
            添加 Provider Key
          </button>
        </div>

        {authErrorMessage ? (
          <div role="alert" className="mb-4 rounded-xl border border-destructive/30 bg-destructive/5 px-4 py-3 text-sm text-destructive">
            {authErrorMessage}
          </div>
        ) : null}

        {showAddForm && (
          <div className="mb-4 rounded-xl border border-border/80 bg-muted/10 p-4">
            <h3 className="mb-3 text-sm font-medium text-foreground">添加新的 Provider 验证信息</h3>
            <div className="space-y-3">
              <div>
                <label className="block text-xs font-medium text-muted-foreground">Provider</label>
                <select
                  value={addForm.providerCode}
                  onChange={(e) => setAddForm((f) => ({ ...f, providerCode: e.target.value }))}
                  className="mt-1 w-full rounded-lg border border-border bg-white px-3 py-2 text-sm text-foreground focus:outline-none focus:ring-2 focus:ring-primary/30"
                >
                  <option value="">选择 Provider…</option>
                  {unconfiguredProviders.map((p) => (
                    <option key={p.providerCode} value={p.providerCode}>
                      {p.providerCode} {p.description ? `— ${p.description}` : ''}
                    </option>
                  ))}
                </select>
              </div>
              <div>
                <label className="block text-xs font-medium text-muted-foreground">API Key</label>
                <input
                  type="password"
                  value={addForm.key}
                  onChange={(e) => setAddForm((f) => ({ ...f, key: e.target.value }))}
                  placeholder="输入 API Key"
                  className="mt-1 w-full rounded-lg border border-border bg-white px-3 py-2 text-sm text-foreground focus:outline-none focus:ring-2 focus:ring-primary/30"
                />
              </div>
              <div>
                <label className="block text-xs font-medium text-muted-foreground">描述（可选）</label>
                <input
                  type="text"
                  value={addForm.description}
                  onChange={(e) => setAddForm((f) => ({ ...f, description: e.target.value }))}
                  placeholder="可选描述"
                  className="mt-1 w-full rounded-lg border border-border bg-white px-3 py-2 text-sm text-foreground focus:outline-none focus:ring-2 focus:ring-primary/30"
                />
              </div>
              <div className="flex gap-2">
                <button
                  type="button"
                  onClick={() => {
                    void handleAddSubmit()
                  }}
                  disabled={adding || !addForm.providerCode || !addForm.key}
                  className="inline-flex items-center gap-2 rounded-lg bg-primary px-4 py-2 text-sm font-medium text-primary-foreground transition hover:opacity-95 disabled:cursor-not-allowed disabled:opacity-60"
                >
                  {adding ? <LoaderCircle className="h-4 w-4 animate-spin" /> : <Plus className="h-4 w-4" />}
                  确认添加
                </button>
                <button
                  type="button"
                  onClick={() => {
                    setShowAddForm(false)
                    setAddForm({ providerCode: '', key: '', description: '' })
                  }}
                  className="rounded-lg border border-border px-3 py-1.5 text-sm font-medium text-foreground transition hover:bg-muted"
                >
                  取消
                </button>
              </div>
            </div>
          </div>
        )}

        {authLoading ? (
          <div className="flex min-h-40 items-center justify-center gap-2 rounded-xl border border-dashed border-border/80 bg-muted/10 text-sm text-muted-foreground">
            <LoaderCircle className="h-4 w-4 animate-spin" />
            正在加载 Provider 验证信息…
          </div>
        ) : auths.length === 0 ? (
          <div className="rounded-xl border border-dashed border-border/80 bg-muted/10 px-4 py-10 text-center text-sm text-muted-foreground">
            暂无 Provider 验证信息，点击"添加 Provider Key"开始配置。
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-sm">
              <thead>
                <tr className="border-b border-border/60 text-left text-xs font-medium text-muted-foreground">
                  <th className="pb-2 pr-4">Provider</th>
                  <th className="pb-2 pr-4">Key（后四位）</th>
                  <th className="pb-2 pr-4">状态</th>
                  <th className="pb-2 pr-4">描述</th>
                  <th className="pb-2 pr-4">更新时间</th>
                  <th className="pb-2">操作</th>
                </tr>
              </thead>
              <tbody>
                {auths.map((auth) => (
                  <tr key={auth.id} className="border-b border-border/30 last:border-0">
                    <td className="py-3 pr-4 font-medium text-foreground">{auth.providerCode}</td>
                    <td className="py-3 pr-4 font-mono text-muted-foreground">{auth.authPayloadMasked ?? '—'}</td>
                    <td className="py-3 pr-4">
                      {auth.status === 'ENABLED' ? (
                        <span className="inline-flex items-center gap-1 rounded-full bg-green-50 px-2 py-0.5 text-xs font-medium text-green-700">
                          <Shield className="h-3 w-3" /> 已启用
                        </span>
                      ) : (
                        <span className="inline-flex items-center gap-1 rounded-full bg-gray-100 px-2 py-0.5 text-xs font-medium text-gray-500">
                          <ShieldOff className="h-3 w-3" /> 已禁用
                        </span>
                      )}
                    </td>
                    <td className="py-3 pr-4 text-muted-foreground">{auth.description ?? '—'}</td>
                    <td className="py-3 pr-4 text-muted-foreground">{auth.updatedTime ?? '—'}</td>
                    <td className="py-3">
                      <div className="flex items-center gap-2">
                        <button
                          type="button"
                          onClick={() => {
                            setUpdatingId(auth.id)
                            setUpdateForm({ key: '', description: auth.description ?? '' })
                            setAuthErrorMessage(null)
                          }}
                          className="rounded-lg border border-border px-2 py-1 text-xs font-medium text-foreground transition hover:bg-muted"
                        >
                          更新 Key
                        </button>
                        <button
                          type="button"
                          onClick={() => {
                            void handleToggleStatus(auth)
                          }}
                          className={`rounded-lg px-2 py-1 text-xs font-medium transition ${
                            auth.status === 'ENABLED'
                              ? 'border border-red-200 text-red-600 hover:bg-red-50'
                              : 'border border-green-200 text-green-600 hover:bg-green-50'
                          }`}
                        >
                          {auth.status === 'ENABLED' ? '禁用' : '启用'}
                        </button>
                      </div>
                      {updatingId === auth.id && (
                        <div className="mt-2 rounded-lg border border-border/80 bg-muted/10 p-3">
                          <div className="space-y-2">
                            <input
                              type="password"
                              value={updateForm.key}
                              onChange={(e) => setUpdateForm((f) => ({ ...f, key: e.target.value }))}
                              placeholder="输入新的 API Key"
                              className="w-full rounded-lg border border-border bg-white px-3 py-2 text-sm text-foreground focus:outline-none focus:ring-2 focus:ring-primary/30"
                            />
                            <div className="flex gap-2">
                              <button
                                type="button"
                                onClick={() => {
                                  void handleUpdateSubmit()
                                }}
                                disabled={submittingUpdate || !updateForm.key}
                                className="inline-flex items-center gap-1 rounded-lg bg-primary px-3 py-1.5 text-xs font-medium text-primary-foreground transition hover:opacity-95 disabled:cursor-not-allowed disabled:opacity-60"
                              >
                                {submittingUpdate ? <LoaderCircle className="h-3 w-3 animate-spin" /> : <Key className="h-3 w-3" />}
                                确认更新
                              </button>
                              <button
                                type="button"
                                onClick={() => {
                                  setUpdatingId(null)
                                  setUpdateForm({ key: '', description: '' })
                                }}
                                className="rounded-lg border border-border px-2 py-1 text-xs font-medium text-foreground transition hover:bg-muted"
                              >
                                取消
                              </button>
                            </div>
                          </div>
                        </div>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>
    </div>
  )
}

export default InternalModelSyncView
