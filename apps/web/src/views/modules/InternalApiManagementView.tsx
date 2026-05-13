import { useCallback, useEffect, useState } from 'react'
import {
  AlertCircle,
  CheckCircle2,
  LoaderCircle,
  Pencil,
  Plug,
  Plus,
  Power,
  PowerOff,
  RefreshCw,
  Trash2,
  XCircle,
} from 'lucide-react'
import {
  type ApiConfig,
  type ApiConfigForm,
  type ApiStatus,
  type SyncFrequency,
  type SyncStatus,
  createApiConfig,
  deleteApiConfig,
  listApiConfigs,
  testApiConnection,
  triggerSync,
  updateApiConfig,
} from '@/lib/apiManagementService'

const SYNC_FREQUENCY_LABEL: Record<SyncFrequency, string> = {
  DAILY: '每日',
  HOURLY: '每小时',
  MANUAL: '手动',
}

const STATUS_LABEL: Record<ApiStatus, { text: string; className: string }> = {
  ACTIVE: { text: '正常', className: 'bg-green-50 text-green-700' },
  INACTIVE: { text: '已停用', className: 'bg-gray-100 text-gray-500' },
  ERROR: { text: '异常', className: 'bg-red-50 text-red-600' },
}

const SYNC_STATUS_LABEL: Record<SyncStatus, { text: string; className: string }> = {
  SUCCESS: { text: '成功', className: 'text-green-600' },
  FAILED: { text: '失败', className: 'text-red-500' },
  RUNNING: { text: '同步中', className: 'text-blue-500' },
}

const DATA_TYPE_OPTIONS = ['用户数据', '订单数据', '商品数据', '库存数据', '售后数据', '营销数据']

const EMPTY_FORM: ApiConfigForm = {
  name: '',
  sourceCompany: '',
  baseUrl: '',
  apiKey: '',
  apiSecret: '',
  syncFrequency: 'DAILY',
  syncTime: '02:00',
  dataTypes: [],
  status: 'ACTIVE',
  remark: '',
}

function InternalApiManagementView() {
  const [configs, setConfigs] = useState<ApiConfig[]>([])
  const [loading, setLoading] = useState(true)
  const [errorMsg, setErrorMsg] = useState<string | null>(null)
  const [showForm, setShowForm] = useState(false)
  const [editingId, setEditingId] = useState<string | null>(null)
  const [form, setForm] = useState<ApiConfigForm>(EMPTY_FORM)
  const [submitting, setSubmitting] = useState(false)
  const [testingId, setTestingId] = useState<string | null>(null)
  const [testResult, setTestResult] = useState<{ id: string; success: boolean; message: string; latencyMs: number } | null>(null)
  const [syncingId, setSyncingId] = useState<string | null>(null)
  const [deletingId, setDeletingId] = useState<string | null>(null)

  const loadData = useCallback(async () => {
    setLoading(true)
    setErrorMsg(null)
    try {
      const items = await listApiConfigs()
      setConfigs(items)
    } catch (err) {
      setErrorMsg(err instanceof Error ? err.message : '加载失败')
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    void loadData()
  }, [loadData])

  const openCreate = () => {
    setEditingId(null)
    setForm(EMPTY_FORM)
    setShowForm(true)
    setErrorMsg(null)
    setTestResult(null)
  }

  const openEdit = (cfg: ApiConfig) => {
    setEditingId(cfg.id)
    setForm({
      name: cfg.name,
      sourceCompany: cfg.sourceCompany,
      baseUrl: cfg.baseUrl,
      apiKey: cfg.apiKey,
      apiSecret: cfg.apiSecret,
      syncFrequency: cfg.syncFrequency,
      syncTime: cfg.syncTime,
      dataTypes: cfg.dataTypes,
      status: cfg.status,
      remark: cfg.remark,
    })
    setShowForm(true)
    setErrorMsg(null)
    setTestResult(null)
  }

  const handleSubmit = async () => {
    if (!form.name || !form.sourceCompany || !form.baseUrl) return
    setSubmitting(true)
    setErrorMsg(null)
    try {
      if (editingId) {
        await updateApiConfig(editingId, form)
      } else {
        await createApiConfig(form)
      }
      setShowForm(false)
      setForm(EMPTY_FORM)
      setEditingId(null)
      await loadData()
    } catch (err) {
      setErrorMsg(err instanceof Error ? err.message : '保存失败')
    } finally {
      setSubmitting(false)
    }
  }

  const handleDelete = async (id: string) => {
    setDeletingId(id)
    setErrorMsg(null)
    try {
      await deleteApiConfig(id)
      await loadData()
    } catch (err) {
      setErrorMsg(err instanceof Error ? err.message : '删除失败')
    } finally {
      setDeletingId(null)
    }
  }

  const handleTest = async (cfg: ApiConfig) => {
    setTestingId(cfg.id)
    setTestResult(null)
    try {
      const result = await testApiConnection(cfg.id)
      setTestResult({ id: cfg.id, ...result })
    } catch (err) {
      setTestResult({ id: cfg.id, success: false, message: err instanceof Error ? err.message : '测试失败', latencyMs: 0 })
    } finally {
      setTestingId(null)
    }
  }

  const handleSync = async (cfg: ApiConfig) => {
    setSyncingId(cfg.id)
    setErrorMsg(null)
    try {
      await triggerSync(cfg.id)
      await loadData()
    } catch (err) {
      setErrorMsg(err instanceof Error ? err.message : '同步失败')
    } finally {
      setSyncingId(null)
    }
  }

  const toggleDataType = (dt: string) => {
    setForm((f) => ({
      ...f,
      dataTypes: f.dataTypes.includes(dt) ? f.dataTypes.filter((d) => d !== dt) : [...f.dataTypes, dt],
    }))
  }

  return (
    <div className="space-y-6">
      {/* Header */}
      <section className="rounded-2xl border border-border/80 bg-white p-6 shadow-sm">
        <div className="flex flex-col gap-4 lg:flex-row lg:items-start lg:justify-between">
          <div className="space-y-2">
            <div>
              <h1 className="text-2xl font-semibold text-foreground">API管理</h1>
              <p className="mt-1 text-sm text-muted-foreground">
                管理甲方数据接口配置，支持每日自动同步。
              </p>
            </div>
          </div>
          <button
            type="button"
            onClick={openCreate}
            className="inline-flex items-center justify-center gap-2 rounded-lg bg-primary px-4 py-2 text-sm font-medium text-primary-foreground transition hover:opacity-95"
          >
            <Plus className="h-4 w-4" />
            新增接口
          </button>
        </div>

        {errorMsg && (
          <div role="alert" className="mt-4 rounded-xl border border-destructive/30 bg-destructive/5 px-4 py-3 text-sm text-destructive">
            {errorMsg}
          </div>
        )}
      </section>

      {/* Form Dialog */}
      {showForm && (
        <section className="rounded-2xl border border-primary/30 bg-white p-6 shadow-sm">
          <div className="mb-4 flex items-center justify-between">
            <h2 className="text-lg font-semibold text-foreground">{editingId ? '编辑接口' : '新增接口'}</h2>
            <button
              type="button"
              onClick={() => { setShowForm(false); setEditingId(null); setForm(EMPTY_FORM) }}
              className="rounded-lg p-1 text-muted-foreground transition hover:bg-muted hover:text-foreground"
            >
              <XCircle className="h-5 w-5" />
            </button>
          </div>

          <div className="grid gap-4 sm:grid-cols-2">
            <div>
              <label className="block text-xs font-medium text-muted-foreground">接口名称 *</label>
              <input
                type="text"
                value={form.name}
                onChange={(e) => setForm((f) => ({ ...f, name: e.target.value }))}
                placeholder="如：用户数据同步"
                className="mt-1 w-full rounded-lg border border-border bg-white px-3 py-2 text-sm text-foreground focus:outline-none focus:ring-2 focus:ring-primary/30"
              />
            </div>
            <div>
              <label className="block text-xs font-medium text-muted-foreground">甲方公司 *</label>
              <input
                type="text"
                value={form.sourceCompany}
                onChange={(e) => setForm((f) => ({ ...f, sourceCompany: e.target.value }))}
                placeholder="甲方公司名称"
                className="mt-1 w-full rounded-lg border border-border bg-white px-3 py-2 text-sm text-foreground focus:outline-none focus:ring-2 focus:ring-primary/30"
              />
            </div>
            <div className="sm:col-span-2">
              <label className="block text-xs font-medium text-muted-foreground">接口地址 *</label>
              <input
                type="text"
                value={form.baseUrl}
                onChange={(e) => setForm((f) => ({ ...f, baseUrl: e.target.value }))}
                placeholder="https://api.example.com/v1"
                className="mt-1 w-full rounded-lg border border-border bg-white px-3 py-2 text-sm text-foreground focus:outline-none focus:ring-2 focus:ring-primary/30"
              />
            </div>
            <div>
              <label className="block text-xs font-medium text-muted-foreground">API Key</label>
              <input
                type="text"
                value={form.apiKey}
                onChange={(e) => setForm((f) => ({ ...f, apiKey: e.target.value }))}
                placeholder="输入 API Key"
                className="mt-1 w-full rounded-lg border border-border bg-white px-3 py-2 text-sm text-foreground focus:outline-none focus:ring-2 focus:ring-primary/30"
              />
            </div>
            <div>
              <label className="block text-xs font-medium text-muted-foreground">API Secret</label>
              <input
                type="password"
                value={form.apiSecret}
                onChange={(e) => setForm((f) => ({ ...f, apiSecret: e.target.value }))}
                placeholder="输入 API Secret"
                className="mt-1 w-full rounded-lg border border-border bg-white px-3 py-2 text-sm text-foreground focus:outline-none focus:ring-2 focus:ring-primary/30"
              />
            </div>
            <div>
              <label className="block text-xs font-medium text-muted-foreground">同步频率</label>
              <select
                value={form.syncFrequency}
                onChange={(e) => setForm((f) => ({ ...f, syncFrequency: e.target.value as SyncFrequency }))}
                className="mt-1 w-full rounded-lg border border-border bg-white px-3 py-2 text-sm text-foreground focus:outline-none focus:ring-2 focus:ring-primary/30"
              >
                <option value="DAILY">每日</option>
                <option value="HOURLY">每小时</option>
                <option value="MANUAL">手动</option>
              </select>
            </div>
            <div>
              <label className="block text-xs font-medium text-muted-foreground">同步时间</label>
              <input
                type="time"
                value={form.syncTime}
                onChange={(e) => setForm((f) => ({ ...f, syncTime: e.target.value }))}
                disabled={form.syncFrequency === 'MANUAL'}
                className="mt-1 w-full rounded-lg border border-border bg-white px-3 py-2 text-sm text-foreground focus:outline-none focus:ring-2 focus:ring-primary/30 disabled:opacity-50"
              />
            </div>
            <div className="sm:col-span-2">
              <label className="block text-xs font-medium text-muted-foreground mb-1">拉取数据类型</label>
              <div className="flex flex-wrap gap-2">
                {DATA_TYPE_OPTIONS.map((dt) => (
                  <button
                    key={dt}
                    type="button"
                    onClick={() => toggleDataType(dt)}
                    className={`rounded-full border px-3 py-1 text-xs font-medium transition ${
                      form.dataTypes.includes(dt)
                        ? 'border-primary bg-primary/10 text-primary'
                        : 'border-border text-muted-foreground hover:border-primary/50'
                    }`}
                  >
                    {dt}
                  </button>
                ))}
              </div>
            </div>
            <div className="sm:col-span-2">
              <label className="block text-xs font-medium text-muted-foreground">备注</label>
              <textarea
                value={form.remark}
                onChange={(e) => setForm((f) => ({ ...f, remark: e.target.value }))}
                placeholder="可选备注信息"
                rows={2}
                className="mt-1 w-full rounded-lg border border-border bg-white px-3 py-2 text-sm text-foreground focus:outline-none focus:ring-2 focus:ring-primary/30"
              />
            </div>
          </div>

          <div className="mt-4 flex gap-2">
            <button
              type="button"
              onClick={() => void handleSubmit()}
              disabled={submitting || !form.name || !form.sourceCompany || !form.baseUrl}
              className="inline-flex items-center gap-2 rounded-lg bg-primary px-4 py-2 text-sm font-medium text-primary-foreground transition hover:opacity-95 disabled:cursor-not-allowed disabled:opacity-60"
            >
              {submitting ? <LoaderCircle className="h-4 w-4 animate-spin" /> : <CheckCircle2 className="h-4 w-4" />}
              {editingId ? '保存修改' : '确认新增'}
            </button>
            <button
              type="button"
              onClick={() => { setShowForm(false); setEditingId(null); setForm(EMPTY_FORM) }}
              className="rounded-lg border border-border px-4 py-2 text-sm font-medium text-foreground transition hover:bg-muted"
            >
              取消
            </button>
          </div>
        </section>
      )}

      {/* Config List */}
      <section className="rounded-2xl border border-border/80 bg-white p-6 shadow-sm">
        <h2 className="mb-4 text-lg font-semibold text-foreground">接口列表</h2>

        {loading ? (
          <div className="flex min-h-40 items-center justify-center gap-2 rounded-xl border border-dashed border-border/80 bg-muted/10 text-sm text-muted-foreground">
            <LoaderCircle className="h-4 w-4 animate-spin" />
            正在加载...
          </div>
        ) : configs.length === 0 ? (
          <div className="rounded-xl border border-dashed border-border/80 bg-muted/10 px-4 py-10 text-center text-sm text-muted-foreground">
            暂无 API 配置，点击"新增接口"开始配置。
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-sm">
              <thead>
                <tr className="border-b border-border/60 text-left text-xs font-medium text-muted-foreground">
                  <th className="pb-2 pr-4">接口名称</th>
                  <th className="pb-2 pr-4">甲方公司</th>
                  <th className="pb-2 pr-4">同步频率</th>
                  <th className="pb-2 pr-4">数据类型</th>
                  <th className="pb-2 pr-4">上次同步</th>
                  <th className="pb-2 pr-4">同步状态</th>
                  <th className="pb-2 pr-4">状态</th>
                  <th className="pb-2">操作</th>
                </tr>
              </thead>
              <tbody>
                {configs.map((cfg) => {
                  const syncLabel = cfg.lastSyncStatus ? SYNC_STATUS_LABEL[cfg.lastSyncStatus] : null
                  return (
                    <tr key={cfg.id} className="border-b border-border/30 last:border-0">
                      <td className="py-3 pr-4 font-medium text-foreground">{cfg.name}</td>
                      <td className="py-3 pr-4 text-muted-foreground">{cfg.sourceCompany}</td>
                      <td className="py-3 pr-4 text-muted-foreground">
                        {SYNC_FREQUENCY_LABEL[cfg.syncFrequency]}
                        {cfg.syncFrequency !== 'MANUAL' ? ` ${cfg.syncTime}` : ''}
                      </td>
                      <td className="py-3 pr-4">
                        <div className="flex flex-wrap gap-1">
                          {cfg.dataTypes.map((dt) => (
                            <span key={dt} className="rounded bg-primary/10 px-1.5 py-0.5 text-[10px] text-primary">{dt}</span>
                          ))}
                        </div>
                      </td>
                      <td className="py-3 pr-4 text-muted-foreground">{cfg.lastSyncAt ?? '—'}</td>
                      <td className="py-3 pr-4">
                        {syncLabel ? (
                          <span className={`inline-flex items-center gap-1 text-xs ${syncLabel.className}`}>
                            {cfg.lastSyncStatus === 'SUCCESS' && <CheckCircle2 className="h-3 w-3" />}
                            {cfg.lastSyncStatus === 'FAILED' && <XCircle className="h-3 w-3" />}
                            {cfg.lastSyncStatus === 'RUNNING' && <LoaderCircle className="h-3 w-3 animate-spin" />}
                            {syncLabel.text}
                          </span>
                        ) : (
                          <span className="text-xs text-muted-foreground">—</span>
                        )}
                      </td>
                      <td className="py-3 pr-4">
                        <span className={`inline-flex items-center rounded-full px-2 py-0.5 text-xs font-medium ${STATUS_LABEL[cfg.status].className}`}>
                          {STATUS_LABEL[cfg.status].text}
                        </span>
                      </td>
                      <td className="py-3">
                        <div className="flex items-center gap-1.5">
                          <button
                            type="button"
                            onClick={() => handleTest(cfg)}
                            disabled={testingId === cfg.id}
                            className="rounded-lg border border-border px-2 py-1 text-xs font-medium text-foreground transition hover:bg-muted disabled:opacity-50"
                            title="测试连接"
                          >
                            {testingId === cfg.id ? <LoaderCircle className="h-3 w-3 animate-spin" /> : '测试'}
                          </button>
                          <button
                            type="button"
                            onClick={() => void handleSync(cfg)}
                            disabled={syncingId === cfg.id}
                            className="rounded-lg border border-border px-2 py-1 text-xs font-medium text-foreground transition hover:bg-muted disabled:opacity-50"
                            title="手动同步"
                          >
                            {syncingId === cfg.id ? <LoaderCircle className="h-3 w-3 animate-spin" /> : <RefreshCw className="h-3 w-3" />}
                          </button>
                          <button
                            type="button"
                            onClick={() => openEdit(cfg)}
                            className="rounded-lg border border-border px-2 py-1 text-xs font-medium text-foreground transition hover:bg-muted"
                            title="编辑"
                          >
                            <Pencil className="h-3 w-3" />
                          </button>
                          <button
                            type="button"
                            onClick={() => void (async () => {
                              const next = cfg.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE'
                              try {
                                await updateApiConfig(cfg.id, {
                                  name: cfg.name, sourceCompany: cfg.sourceCompany, baseUrl: cfg.baseUrl,
                                  apiKey: cfg.apiKey, apiSecret: cfg.apiSecret, syncFrequency: cfg.syncFrequency,
                                  syncTime: cfg.syncTime, dataTypes: cfg.dataTypes, status: next as ApiStatus, remark: cfg.remark,
                                })
                                await loadData()
                              } catch (err) { setErrorMsg(err instanceof Error ? err.message : '操作失败') }
                            })()}
                            className={`rounded-lg px-2 py-1 text-xs font-medium transition ${
                              cfg.status === 'ACTIVE'
                                ? 'border border-yellow-200 text-yellow-600 hover:bg-yellow-50'
                                : 'border border-green-200 text-green-600 hover:bg-green-50'
                            }`}
                            title={cfg.status === 'ACTIVE' ? '停用' : '启用'}
                          >
                            {cfg.status === 'ACTIVE' ? <PowerOff className="h-3 w-3" /> : <Power className="h-3 w-3" />}
                          </button>
                          <button
                            type="button"
                            onClick={() => { if (confirm('确认删除该接口配置？')) void handleDelete(cfg.id) }}
                            disabled={deletingId === cfg.id}
                            className="rounded-lg border border-red-200 px-2 py-1 text-xs font-medium text-red-600 transition hover:bg-red-50 disabled:opacity-50"
                            title="删除"
                          >
                            {deletingId === cfg.id ? <LoaderCircle className="h-3 w-3 animate-spin" /> : <Trash2 className="h-3 w-3" />}
                          </button>
                        </div>
                        {testResult && testResult.id === cfg.id && (
                          <div className={`mt-2 rounded-lg border px-3 py-2 text-xs ${testResult.success ? 'border-green-200 bg-green-50 text-green-700' : 'border-red-200 bg-red-50 text-red-600'}`}>
                            <div className="flex items-center gap-1">
                              {testResult.success ? <CheckCircle2 className="h-3 w-3" /> : <AlertCircle className="h-3 w-3" />}
                              {testResult.message}（{testResult.latencyMs}ms）
                            </div>
                          </div>
                        )}
                      </td>
                    </tr>
                  )
                })}
              </tbody>
            </table>
          </div>
        )}
      </section>
    </div>
  )
}

export default InternalApiManagementView
