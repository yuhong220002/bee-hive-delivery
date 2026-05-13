import { useCallback, useEffect, useMemo, useState } from 'react'
import { Bot, LoaderCircle, Save } from 'lucide-react'
import {
  JuziAgentBindingRequestError,
  type AiModelOption,
  type AiProviderOption,
  type JuziAgentBinding,
  listAiModels,
  listAiProviders,
  listJuziAgentBindings,
  updateJuziAgentBinding,
} from '@/lib/juziAgentBindingService'

function getErrorMessage(error: unknown) {
  if (error instanceof JuziAgentBindingRequestError) {
    return error.message || '服务暂时不可用，请稍后重试。'
  }
  return error instanceof Error ? error.message : '服务暂时不可用，请稍后重试。'
}

type DraftState = {
  providerCode: string
  modelCode: string
  isSaving: boolean
  error: string | null
  successMessage: string | null
}

function BindingRow({
  binding,
  providers,
  models,
  onSaveSuccess,
}: {
  binding: JuziAgentBinding
  providers: AiProviderOption[]
  models: AiModelOption[]
  onSaveSuccess: (updated: JuziAgentBinding) => void
}) {
  const [draft, setDraft] = useState<DraftState>({
    providerCode: binding.providerCode,
    modelCode: binding.modelCode,
    isSaving: false,
    error: null,
    successMessage: null,
  })

  useEffect(() => {
    if (draft.successMessage) {
      const timer = setTimeout(() => {
        setDraft((prev) => ({ ...prev, successMessage: null }))
      }, 3000)
      return () => clearTimeout(timer)
    }
  }, [draft.successMessage])

  useEffect(() => {
    setDraft((prev) => ({
      ...prev,
      providerCode: binding.providerCode,
      modelCode: binding.modelCode,
    }))
  }, [binding])

  const enabledProviders = useMemo(() => {
    return providers.filter((p) => p.status === 'ENABLED')
  }, [providers])

  const filteredModels = useMemo(() => {
    return models.filter((m) => m.providerCode === draft.providerCode)
  }, [models, draft.providerCode])

  const isProviderStale = draft.providerCode !== '' && !enabledProviders.some((p) => p.providerCode === draft.providerCode)
  const isModelStale = draft.modelCode !== '' && !filteredModels.some((m) => m.modelCode === draft.modelCode)
  const canSave = !draft.isSaving && draft.providerCode !== '' && draft.modelCode !== '' && !isProviderStale && !isModelStale && (draft.providerCode !== binding.providerCode || draft.modelCode !== binding.modelCode)

  const handleProviderChange = (e: React.ChangeEvent<HTMLSelectElement>) => {
    const newProviderCode = e.target.value
    setDraft((prev) => ({
      ...prev,
      providerCode: newProviderCode,
      modelCode: models.filter((m) => m.providerCode === newProviderCode).some((m) => m.modelCode === prev.modelCode) ? prev.modelCode : '',
      error: null,
      successMessage: null,
    }))
  }

  const handleModelChange = (e: React.ChangeEvent<HTMLSelectElement>) => {
    setDraft((prev) => ({
      ...prev,
      modelCode: e.target.value,
      error: null,
      successMessage: null,
    }))
  }

  const handleSave = async () => {
    if (!canSave) {
      return
    }

    setDraft((prev) => ({ ...prev, isSaving: true, error: null, successMessage: null }))
    try {
      const updated = await updateJuziAgentBinding(binding.bindingId, {
        agentId: binding.agentId,
        providerCode: draft.providerCode,
        modelCode: draft.modelCode,
        description: binding.description,
      })
      setDraft((prev) => ({ ...prev, isSaving: false, successMessage: '保存成功' }))
      onSaveSuccess(updated)
    } catch (error) {
      setDraft((prev) => ({ ...prev, isSaving: false, error: getErrorMessage(error) }))
    }
  }

  return (
    <div className="flex flex-col gap-4 rounded-xl border border-border/70 bg-muted/5 p-4">
      <div className="flex flex-wrap items-start justify-between gap-4">
        <div className="flex flex-wrap gap-x-6 gap-y-2 text-sm">
          <div>
            <span className="text-muted-foreground">机器人: </span>
            <span className="font-medium text-foreground">
              {binding.botNickName ?? '未知机器人'}
            </span>
          </div>
          <div>
            <span className="text-muted-foreground">AI 代理: </span>
            <span className="font-medium text-foreground">
              {binding.agentName ?? '未知代理'}
            </span>
          </div>
          <div>
            <span className="text-muted-foreground">状态: </span>
            <span className="font-medium text-foreground">{binding.status}</span>
          </div>
        </div>
        <button
          type="button"
          onClick={() => {
            void handleSave()
          }}
          disabled={!canSave}
          className="inline-flex h-8 items-center justify-center gap-1.5 rounded-lg bg-primary px-3 text-xs font-medium text-primary-foreground transition hover:opacity-95 disabled:cursor-not-allowed disabled:opacity-60"
        >
          {draft.isSaving ? <LoaderCircle className="h-3.5 w-3.5 animate-spin" /> : <Save className="h-3.5 w-3.5" />}
          保存
        </button>
      </div>

      <div className="grid gap-4 sm:grid-cols-2">
        <div className="space-y-1.5">
          <label className="text-sm font-medium text-foreground">AI 供应商 (Provider)</label>
          <select
            value={draft.providerCode}
            onChange={handleProviderChange}
            className="w-full rounded-lg border border-border/70 bg-background px-3 py-2 text-sm focus:border-primary focus:outline-none focus:ring-1 focus:ring-primary"
          >
            <option value="" disabled>请选择供应商</option>
            {enabledProviders.map((p) => (
              <option key={p.id} value={p.providerCode}>{p.providerCode}</option>
            ))}
            {isProviderStale && <option value={draft.providerCode} disabled>{draft.providerCode} (无效)</option>}
          </select>
          {isProviderStale && (
            <p className="text-xs text-destructive">当前供应商不可用，请重新选择</p>
          )}
        </div>

        <div className="space-y-1.5">
          <label className="text-sm font-medium text-foreground">AI 模型 (Model)</label>
          <select
            value={draft.modelCode}
            onChange={handleModelChange}
            disabled={!draft.providerCode || enabledProviders.length === 0}
            className="w-full rounded-lg border border-border/70 bg-background px-3 py-2 text-sm focus:border-primary focus:outline-none focus:ring-1 focus:ring-primary disabled:cursor-not-allowed disabled:opacity-60"
          >
            <option value="" disabled>请选择模型</option>
            {filteredModels.map((m) => (
              <option key={m.id} value={m.modelCode}>{m.modelCode}</option>
            ))}
            {isModelStale && <option value={draft.modelCode} disabled>{draft.modelCode} (无效)</option>}
          </select>
          {isModelStale && (
            <p className="text-xs text-destructive">当前模型不可用，请重新选择</p>
          )}
        </div>
      </div>

      {(draft.error || draft.successMessage) && (
        <div
          role="alert"
          className={`rounded-lg px-3 py-2 text-sm ${
            draft.error
              ? 'border border-destructive/30 bg-destructive/5 text-destructive'
              : 'border border-emerald-500/30 bg-emerald-500/5 text-emerald-600'
          }`}
        >
          {draft.error || draft.successMessage}
        </div>
      )}
    </div>
  )
}

function InternalJuziAgentBindingView() {
  const [bindings, setBindings] = useState<JuziAgentBinding[]>([])
  const [providers, setProviders] = useState<AiProviderOption[]>([])
  const [models, setModels] = useState<AiModelOption[]>([])

  const [loading, setLoading] = useState(true)
  const [errorMessage, setErrorMessage] = useState<string | null>(null)

  const loadData = useCallback(async () => {
    setLoading(true)
    setErrorMessage(null)

    try {
      const [bindingsRes, providersRes, modelsRes] = await Promise.all([
        listJuziAgentBindings(),
        listAiProviders(),
        listAiModels(),
      ])

      setBindings(bindingsRes)
      setProviders(providersRes)
      setModels(modelsRes)
    } catch (error) {
      setErrorMessage(getErrorMessage(error))
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    void loadData()
  }, [loadData])

  const handleSaveSuccess = useCallback((updated: JuziAgentBinding) => {
    setBindings((prev) => prev.map((b) => (b.bindingId === updated.bindingId ? updated : b)))
  }, [])

  return (
    <div className="space-y-6">
      <section className="rounded-2xl border border-border/80 bg-white p-6 shadow-sm">
        <div className="flex flex-col gap-4 lg:flex-row lg:items-start lg:justify-between">
          <div className="space-y-2">
            <div className="inline-flex items-center gap-2 rounded-full bg-brand-soft px-3 py-1 text-xs font-medium text-primary">
              <Bot className="h-3.5 w-3.5" />
              内部页面
            </div>
            <div>
              <h1 className="text-2xl font-semibold text-foreground">Juzi模型绑定</h1>
              <p className="mt-1 text-sm text-muted-foreground">
                管理 Juzi 账号绑定的 AI 供应商与模型，为不同的接入端配置不同的模型。
              </p>
            </div>
          </div>
        </div>

        {errorMessage ? (
          <div role="alert" className="mt-4 rounded-xl border border-destructive/30 bg-destructive/5 px-4 py-3 text-sm text-destructive">
            {errorMessage}
          </div>
        ) : null}
      </section>

      <section className="rounded-2xl border border-border/80 bg-white p-6 shadow-sm">
        <div className="mb-4 flex items-center justify-between">
          <h2 className="text-lg font-semibold text-foreground">绑定列表</h2>
        </div>

        {loading ? (
          <div className="flex min-h-40 items-center justify-center gap-2 rounded-xl border border-dashed border-border/80 bg-muted/10 text-sm text-muted-foreground">
            <LoaderCircle className="h-4 w-4 animate-spin" />
            正在加载数据...
          </div>
        ) : bindings.length === 0 && !errorMessage ? (
          <div className="rounded-xl border border-dashed border-border/80 bg-muted/10 px-4 py-10 text-center text-sm text-muted-foreground">
            暂无绑定的账号
          </div>
        ) : (
          <div className="space-y-4">
            {bindings.map((binding) => (
              <BindingRow
                key={binding.id}
                binding={binding}
                providers={providers}
                models={models}
                onSaveSuccess={handleSaveSuccess}
              />
            ))}
          </div>
        )}
      </section>
    </div>
  )
}

export default InternalJuziAgentBindingView
