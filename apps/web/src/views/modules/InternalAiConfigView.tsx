import { type ReactNode, useCallback, useEffect, useMemo, useState } from 'react'
import { LoaderCircle, Pencil, Plus, Settings } from 'lucide-react'
import Dialog from '@/components/widgets/Dialog'
import {
  createAiAgent,
  listAiAgents,
  listAiAgentToolGrants,
  replaceAiAgentToolGrants,
  updateAiAgent,
  updateAiAgentStatus,
  type AiAgent,
  type AiAgentToolGrantItem,
} from '@/lib/aiAgentService'
import {
  createAiPersona,
  getAiPersonas,
  updateAiPersona,
  updateAiPersonaStatus,
  type AiPersona,
} from '@/lib/aiPersonaService'
import {
  createAiReplyStyle,
  listAiReplyStyles,
  updateAiReplyStyle,
  updateAiReplyStyleStatus,
  type AiReplyStyle,
} from '@/lib/aiReplyStyleService'
import {
  createAiToolDefinition,
  listAiToolDefinitions,
  updateAiToolDefinitionStatus,
  type AiToolDefinition,
} from '@/lib/aiToolDefinitionService'

type TabKey = 'agent' | 'persona' | 'reply-style' | 'tool'
type ConfigStatus = 'ENABLED' | 'DISABLED'
type CategoryValue = '' | 'SYS_PRESET'
type TabState = {
  loading: boolean
  loaded: boolean
  error: string | null
  successMessage: string | null
}

type AgentFormState = {
  id?: string
  agentCode: string
  agentName: string
  personaId: string
  replyStyleId: string
  description: string
  grants: Record<string, string>
}

type PersonaFormState = {
  id?: string
  personaCode: string
  personaName: string
  systemPrompt: string
  category: CategoryValue
  description: string
}

type ReplyStyleFormState = {
  id?: string
  styleCode: string
  styleName: string
  stylePrompt: string
  category: CategoryValue
  description: string
}

type ToolFormState = {
  toolCode: string
  toolName: string
  riskLevel: 'LOW' | 'MEDIUM' | 'HIGH'
  sideEffect: boolean
  inputSchema: string
  description: string
}

const TABS: Array<{ key: TabKey; label: string }> = [
  { key: 'agent', label: 'Agent' },
  { key: 'persona', label: 'Persona' },
  { key: 'reply-style', label: '回复风格' },
  { key: 'tool', label: '工具' },
]

const baseInputClass = 'w-full rounded-lg border border-border/70 bg-background px-3 py-2 text-sm focus:border-primary focus:outline-none focus:ring-1 focus:ring-primary'
const primaryButtonClass = 'inline-flex h-8 items-center justify-center gap-1.5 rounded-lg bg-primary px-3 text-xs font-medium text-primary-foreground transition hover:opacity-95 disabled:cursor-not-allowed disabled:opacity-60'
const secondaryButtonClass = 'inline-flex h-8 items-center justify-center gap-1.5 rounded-lg border border-border/70 bg-white px-3 text-xs font-medium text-foreground transition hover:bg-muted/40 disabled:cursor-not-allowed disabled:opacity-60'

const emptyAgentForm = (): AgentFormState => ({
  agentCode: '',
  agentName: '',
  personaId: '',
  replyStyleId: '',
  description: '',
  grants: {},
})

const emptyPersonaForm = (): PersonaFormState => ({
  personaCode: '',
  personaName: '',
  systemPrompt: '',
  category: '',
  description: '',
})

const emptyReplyStyleForm = (): ReplyStyleFormState => ({
  styleCode: '',
  styleName: '',
  stylePrompt: '',
  category: '',
  description: '',
})

const emptyToolForm = (): ToolFormState => ({
  toolCode: '',
  toolName: '',
  riskLevel: 'LOW',
  sideEffect: false,
  inputSchema: '',
  description: '',
})

const createTabState = (): TabState => ({
  loading: false,
  loaded: false,
  error: null,
  successMessage: null,
})

function toOptionalCategory(category: CategoryValue) {
  return category === 'SYS_PRESET' ? category : undefined
}

function getErrorMessage(error: unknown) {
  return error instanceof Error ? error.message : '服务暂时不可用，请稍后重试。'
}

function StatusBadge({ status }: { status: ConfigStatus }) {
  return (
    <span
      className={status === 'ENABLED'
        ? 'inline-flex items-center rounded-full bg-emerald-50 px-2 py-0.5 text-xs font-medium text-emerald-700'
        : 'inline-flex items-center rounded-full bg-gray-100 px-2 py-0.5 text-xs font-medium text-gray-500'}
    >
      {status}
    </span>
  )
}

function AlertMessage({ message, type }: { message: string; type: 'error' | 'success' }) {
  return (
    <div
      role="alert"
      className={type === 'error'
        ? 'rounded-xl border border-destructive/30 bg-destructive/5 px-4 py-3 text-sm text-destructive'
        : 'rounded-lg border border-emerald-500/30 bg-emerald-500/5 px-4 py-3 text-sm text-emerald-600'}
    >
      {message}
    </div>
  )
}

function LoadingState({ text = '正在加载数据...' }: { text?: string }) {
  return (
    <div className="flex min-h-40 items-center justify-center gap-2 rounded-xl border border-dashed border-border/80 bg-muted/10 text-sm text-muted-foreground">
      <LoaderCircle className="h-4 w-4 animate-spin" />
      {text}
    </div>
  )
}

function EmptyState({ text }: { text: string }) {
  return (
    <div className="rounded-xl border border-dashed border-border/80 bg-muted/10 px-4 py-10 text-center text-sm text-muted-foreground">
      {text}
    </div>
  )
}

function Field({ label, children }: { label: string; children: ReactNode }) {
  return (
    <label className="space-y-1.5">
      <span className="text-sm font-medium text-foreground">{label}</span>
      {children}
    </label>
  )
}

function TabButton({ active, label, onClick }: { active: boolean; label: string; onClick: () => void }) {
  return (
    <button
      type="button"
      onClick={onClick}
      className={`inline-flex h-9 items-center justify-center rounded-lg px-4 text-sm font-medium transition ${active
        ? 'bg-primary text-primary-foreground shadow-sm'
        : 'bg-muted/40 text-muted-foreground hover:bg-muted/70 hover:text-foreground'}`}
    >
      {label}
    </button>
  )
}

function SectionTable({
  columns,
  children,
}: {
  columns: string[]
  children: ReactNode
}) {
  return (
    <div className="overflow-x-auto rounded-xl border border-border/80 bg-white">
      <table className="min-w-full text-left text-sm">
        <thead className="bg-muted/60 text-xs uppercase tracking-[0.12em] text-muted-foreground">
          <tr>
            {columns.map((column) => (
              <th key={column} className="px-4 py-3 font-medium">{column}</th>
            ))}
          </tr>
        </thead>
        <tbody>{children}</tbody>
      </table>
    </div>
  )
}

function AgentDialog({
  open,
  title,
  form,
  personas,
  styles,
  tools,
  saving,
  loadingGrants,
  error,
  onClose,
  onSubmit,
  onChange,
}: {
  open: boolean
  title: string
  form: AgentFormState
  personas: AiPersona[]
  styles: AiReplyStyle[]
  tools: AiToolDefinition[]
  saving: boolean
  loadingGrants: boolean
  error: string | null
  onClose: () => void
  onSubmit: () => void
  onChange: (updater: (prev: AgentFormState) => AgentFormState) => void
}) {
  if (!open) return null

  const enabledPersonas = personas.filter((item) => item.status === 'ENABLED' || item.id === form.personaId)
  const availableStyles = styles.filter((item) => item.status === 'ENABLED' || item.id === form.replyStyleId)
  const availableTools = tools.filter((item) => item.status === 'ENABLED' || form.grants[item.toolCode] !== undefined)

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4">
      <div className="fixed inset-0 bg-black/40 backdrop-blur-sm" onClick={onClose} />
      <div className="relative z-50 w-full max-w-3xl rounded-xl border border-border/80 bg-white shadow-elevated">
        <div className="flex items-center justify-between border-b border-border/70 px-5 py-3">
          <p className="text-sm font-semibold text-foreground">{title}</p>
          <button type="button" onClick={onClose} className={secondaryButtonClass}>取消</button>
        </div>
        <div className="max-h-[80vh] space-y-5 overflow-y-auto px-5 py-4">
          {error ? <AlertMessage message={error} type="error" /> : null}
          <div className="grid gap-4 md:grid-cols-2">
            <Field label="Agent 编码">
              <input
                value={form.agentCode}
                readOnly={Boolean(form.id)}
                onChange={(e) => onChange((prev) => ({ ...prev, agentCode: e.target.value }))}
                className={`${baseInputClass} ${form.id ? 'cursor-not-allowed bg-muted/40' : ''}`}
              />
            </Field>
            <Field label="Agent 名称">
              <input
                value={form.agentName}
                onChange={(e) => onChange((prev) => ({ ...prev, agentName: e.target.value }))}
                className={baseInputClass}
              />
            </Field>
            <Field label="Persona">
              <select
                value={form.personaId}
                onChange={(e) => onChange((prev) => ({ ...prev, personaId: e.target.value }))}
                className={baseInputClass}
              >
                <option value="">请选择 Persona</option>
                {enabledPersonas.map((persona) => (
                  <option key={persona.id} value={persona.id}>{persona.personaName}</option>
                ))}
              </select>
            </Field>
            <Field label="回复风格">
              <select
                value={form.replyStyleId}
                onChange={(e) => onChange((prev) => ({ ...prev, replyStyleId: e.target.value }))}
                className={baseInputClass}
              >
                <option value="">不设置</option>
                {availableStyles.map((style) => (
                  <option key={style.id} value={style.id}>{style.styleName}</option>
                ))}
              </select>
            </Field>
          </div>
          <Field label="描述">
            <textarea
              value={form.description}
              onChange={(e) => onChange((prev) => ({ ...prev, description: e.target.value }))}
              rows={3}
              className={baseInputClass}
            />
          </Field>

          <div className="space-y-3 rounded-xl border border-border/70 bg-muted/10 p-4">
            <div>
              <h3 className="text-sm font-semibold text-foreground">Tool Grants</h3>
              <p className="mt-1 text-xs text-muted-foreground">勾选工具后可为单个工具填写约束说明。</p>
            </div>
            {loadingGrants ? (
              <div className="flex items-center gap-2 text-sm text-muted-foreground">
                <LoaderCircle className="h-4 w-4 animate-spin" />
                正在加载 Tool Grants...
              </div>
            ) : availableTools.length === 0 ? (
              <p className="text-sm text-muted-foreground">暂无可配置工具</p>
            ) : (
              <div className="space-y-4">
                {availableTools.map((tool) => {
                  const checked = form.grants[tool.toolCode] !== undefined
                  return (
                    <div key={tool.toolCode} className="space-y-2 rounded-lg border border-border/70 bg-white p-3">
                      <label className="flex items-center gap-2 text-sm text-foreground">
                        <input
                          type="checkbox"
                          checked={checked}
                          onChange={(e) => onChange((prev) => {
                            if (e.target.checked) {
                              return { ...prev, grants: { ...prev.grants, [tool.toolCode]: prev.grants[tool.toolCode] ?? '' } }
                            }
                            const nextGrants = { ...prev.grants }
                            delete nextGrants[tool.toolCode]
                            return { ...prev, grants: nextGrants }
                          })}
                        />
                        <span className="font-medium">{tool.toolName}</span>
                        <span className="text-xs text-muted-foreground">({tool.toolCode})</span>
                      </label>
                      {checked ? (
                        <textarea
                          value={form.grants[tool.toolCode] ?? ''}
                          onChange={(e) => onChange((prev) => ({
                            ...prev,
                            grants: { ...prev.grants, [tool.toolCode]: e.target.value },
                          }))}
                          rows={2}
                          placeholder="填写工具使用约束，可为空"
                          className={baseInputClass}
                        />
                      ) : null}
                    </div>
                  )
                })}
              </div>
            )}
          </div>
        </div>
        <div className="flex items-center justify-end gap-2 border-t border-border/70 px-5 py-3">
          <button type="button" onClick={onClose} className={secondaryButtonClass}>取消</button>
          <button type="button" onClick={onSubmit} disabled={saving || loadingGrants} className={primaryButtonClass}>保存</button>
        </div>
      </div>
    </div>
  )
}

function InternalAiConfigView() {
  const [activeTab, setActiveTab] = useState<TabKey>('agent')

  const [agentTab, setAgentTab] = useState<TabState>(createTabState)
  const [personaTab, setPersonaTab] = useState<TabState>(createTabState)
  const [replyStyleTab, setReplyStyleTab] = useState<TabState>(createTabState)
  const [toolTab, setToolTab] = useState<TabState>(createTabState)

  const [agents, setAgents] = useState<AiAgent[]>([])
  const [personas, setPersonas] = useState<AiPersona[]>([])
  const [replyStyles, setReplyStyles] = useState<AiReplyStyle[]>([])
  const [tools, setTools] = useState<AiToolDefinition[]>([])

  const [agentDialogOpen, setAgentDialogOpen] = useState(false)
  const [agentDialogMode, setAgentDialogMode] = useState<'create' | 'edit'>('create')
  const [agentForm, setAgentForm] = useState<AgentFormState>(emptyAgentForm)
  const [agentSubmitting, setAgentSubmitting] = useState(false)
  const [agentDialogError, setAgentDialogError] = useState<string | null>(null)
  const [agentGrantsLoading, setAgentGrantsLoading] = useState(false)

  const [personaDialogOpen, setPersonaDialogOpen] = useState(false)
  const [personaDialogMode, setPersonaDialogMode] = useState<'create' | 'edit'>('create')
  const [personaForm, setPersonaForm] = useState<PersonaFormState>(emptyPersonaForm)
  const [personaSubmitting, setPersonaSubmitting] = useState(false)
  const [personaDialogError, setPersonaDialogError] = useState<string | null>(null)

  const [replyStyleDialogOpen, setReplyStyleDialogOpen] = useState(false)
  const [replyStyleDialogMode, setReplyStyleDialogMode] = useState<'create' | 'edit'>('create')
  const [replyStyleForm, setReplyStyleForm] = useState<ReplyStyleFormState>(emptyReplyStyleForm)
  const [replyStyleSubmitting, setReplyStyleSubmitting] = useState(false)
  const [replyStyleDialogError, setReplyStyleDialogError] = useState<string | null>(null)

  const [toolDialogOpen, setToolDialogOpen] = useState(false)
  const [toolForm, setToolForm] = useState<ToolFormState>(emptyToolForm)
  const [toolSubmitting, setToolSubmitting] = useState(false)
  const [toolDialogError, setToolDialogError] = useState<string | null>(null)

  const personaNameMap = useMemo(() => new Map(personas.map((item) => [item.id, item.personaName])), [personas])
  const replyStyleNameMap = useMemo(() => new Map(replyStyles.map((item) => [item.id, item.styleName])), [replyStyles])

  const loadAgents = useCallback(async () => {
    setAgentTab((prev) => ({ ...prev, loading: true, error: null, successMessage: null }))
    try {
      const [agentList, personaList, styleList, toolList] = await Promise.all([
        listAiAgents(),
        getAiPersonas(),
        listAiReplyStyles(),
        listAiToolDefinitions(),
      ])
      setAgents(agentList)
      setPersonas(personaList)
      setReplyStyles(styleList)
      setTools(toolList)
      setAgentTab({ loading: false, loaded: true, error: null, successMessage: null })
    } catch (error) {
      setAgentTab({ loading: false, loaded: true, error: getErrorMessage(error), successMessage: null })
    }
  }, [])

  const loadPersonas = useCallback(async () => {
    setPersonaTab((prev) => ({ ...prev, loading: true, error: null, successMessage: null }))
    try {
      const personaList = await getAiPersonas()
      setPersonas(personaList)
      setPersonaTab({ loading: false, loaded: true, error: null, successMessage: null })
    } catch (error) {
      setPersonaTab({ loading: false, loaded: true, error: getErrorMessage(error), successMessage: null })
    }
  }, [])

  const loadReplyStyles = useCallback(async () => {
    setReplyStyleTab((prev) => ({ ...prev, loading: true, error: null, successMessage: null }))
    try {
      const styleList = await listAiReplyStyles()
      setReplyStyles(styleList)
      setReplyStyleTab({ loading: false, loaded: true, error: null, successMessage: null })
    } catch (error) {
      setReplyStyleTab({ loading: false, loaded: true, error: getErrorMessage(error), successMessage: null })
    }
  }, [])

  const loadTools = useCallback(async () => {
    setToolTab((prev) => ({ ...prev, loading: true, error: null, successMessage: null }))
    try {
      const toolList = await listAiToolDefinitions()
      setTools(toolList)
      setToolTab({ loading: false, loaded: true, error: null, successMessage: null })
    } catch (error) {
      setToolTab({ loading: false, loaded: true, error: getErrorMessage(error), successMessage: null })
    }
  }, [])

  useEffect(() => {
    if (activeTab === 'agent' && !agentTab.loaded && !agentTab.loading) {
      void loadAgents()
    }
    if (activeTab === 'persona' && !personaTab.loaded && !personaTab.loading) {
      void loadPersonas()
    }
    if (activeTab === 'reply-style' && !replyStyleTab.loaded && !replyStyleTab.loading) {
      void loadReplyStyles()
    }
    if (activeTab === 'tool' && !toolTab.loaded && !toolTab.loading) {
      void loadTools()
    }
  }, [activeTab, agentTab.loaded, agentTab.loading, loadAgents, loadPersonas, loadReplyStyles, loadTools, personaTab.loaded, personaTab.loading, replyStyleTab.loaded, replyStyleTab.loading, toolTab.loaded, toolTab.loading])

  useEffect(() => {
    if (!agentTab.successMessage) return
    const timer = setTimeout(() => setAgentTab((prev) => ({ ...prev, successMessage: null })), 2500)
    return () => clearTimeout(timer)
  }, [agentTab.successMessage])

  useEffect(() => {
    if (!personaTab.successMessage) return
    const timer = setTimeout(() => setPersonaTab((prev) => ({ ...prev, successMessage: null })), 2500)
    return () => clearTimeout(timer)
  }, [personaTab.successMessage])

  useEffect(() => {
    if (!replyStyleTab.successMessage) return
    const timer = setTimeout(() => setReplyStyleTab((prev) => ({ ...prev, successMessage: null })), 2500)
    return () => clearTimeout(timer)
  }, [replyStyleTab.successMessage])

  useEffect(() => {
    if (!toolTab.successMessage) return
    const timer = setTimeout(() => setToolTab((prev) => ({ ...prev, successMessage: null })), 2500)
    return () => clearTimeout(timer)
  }, [toolTab.successMessage])

  const openCreateAgentDialog = () => {
    setAgentDialogMode('create')
    setAgentForm(emptyAgentForm())
    setAgentDialogError(null)
    setAgentDialogOpen(true)
    setAgentGrantsLoading(false)
  }

  const openEditAgentDialog = async (agent: AiAgent) => {
    setAgentDialogMode('edit')
    setAgentDialogError(null)
    setAgentDialogOpen(true)
    setAgentGrantsLoading(true)
    setAgentForm({
      id: agent.id,
      agentCode: agent.agentCode,
      agentName: agent.agentName,
      personaId: agent.personaId,
      replyStyleId: agent.replyStyleId ?? '',
      description: agent.description ?? '',
      grants: {},
    })
    try {
      const grants = await listAiAgentToolGrants(agent.id)
      setAgentForm({
        id: agent.id,
        agentCode: agent.agentCode,
        agentName: agent.agentName,
        personaId: agent.personaId,
        replyStyleId: agent.replyStyleId ?? '',
        description: agent.description ?? '',
        grants: Object.fromEntries(grants.map((item) => [item.toolCode, item.constraints ?? ''])),
      })
    } catch (error) {
      setAgentDialogError(getErrorMessage(error))
    } finally {
      setAgentGrantsLoading(false)
    }
  }

  const closeAgentDialog = () => {
    if (agentSubmitting) return
    setAgentDialogOpen(false)
    setAgentDialogError(null)
    setAgentGrantsLoading(false)
  }

  const handleAgentSubmit = async () => {
    if (!agentForm.agentCode.trim() || !agentForm.agentName.trim() || !agentForm.personaId) {
      setAgentDialogError('请完整填写 Agent 编码、名称和 Persona。')
      return
    }
    setAgentSubmitting(true)
    setAgentDialogError(null)
    try {
      const payload = {
        agentName: agentForm.agentName.trim(),
        personaId: agentForm.personaId,
        description: agentForm.description.trim() || undefined,
      }
      const savedAgent = agentForm.id
        ? await updateAiAgent(agentForm.id, {
          ...payload,
          ...(agentForm.replyStyleId ? { replyStyleId: agentForm.replyStyleId } : { clearReplyStyle: true }),
        })
        : await createAiAgent({
          agentCode: agentForm.agentCode.trim(),
          ...payload,
          ...(agentForm.replyStyleId ? { replyStyleId: agentForm.replyStyleId } : {}),
        })

      const selectedGrants: AiAgentToolGrantItem[] = Object.entries(agentForm.grants).map(([toolCode, constraints]) => ({
        toolCode,
        ...(constraints.trim() ? { constraints: constraints.trim() } : {}),
      }))

      await replaceAiAgentToolGrants(savedAgent.id, selectedGrants)
      setAgentDialogOpen(false)
      await loadAgents()
      setAgentTab((prev) => ({ ...prev, successMessage: agentForm.id ? 'Agent 更新成功' : 'Agent 创建成功' }))
    } catch (error) {
      setAgentDialogError(getErrorMessage(error))
    } finally {
      setAgentSubmitting(false)
    }
  }

  const handleAgentStatusToggle = async (agent: AiAgent) => {
    try {
      await updateAiAgentStatus(agent.id, agent.status === 'ENABLED' ? 'DISABLED' : 'ENABLED')
      await loadAgents()
      setAgentTab((prev) => ({ ...prev, successMessage: 'Agent 状态已更新' }))
    } catch (error) {
      setAgentTab((prev) => ({ ...prev, error: getErrorMessage(error) }))
    }
  }

  const openCreatePersonaDialog = () => {
    setPersonaDialogMode('create')
    setPersonaForm(emptyPersonaForm())
    setPersonaDialogError(null)
    setPersonaDialogOpen(true)
  }

  const openEditPersonaDialog = (persona: AiPersona) => {
    setPersonaDialogMode('edit')
    setPersonaForm({
      id: persona.id,
      personaCode: persona.personaCode,
      personaName: persona.personaName,
      systemPrompt: persona.systemPrompt ?? '',
      category: (persona.category ?? '') as CategoryValue,
      description: persona.description ?? '',
    })
    setPersonaDialogError(null)
    setPersonaDialogOpen(true)
  }

  const handlePersonaSubmit = async () => {
    if (!personaForm.personaCode.trim() || !personaForm.personaName.trim()) {
      setPersonaDialogError('请完整填写 Persona 编码和名称。')
      return
    }
    setPersonaSubmitting(true)
    setPersonaDialogError(null)
    try {
      if (personaForm.id) {
        await updateAiPersona(personaForm.id, {
          personaName: personaForm.personaName.trim(),
          systemPrompt: personaForm.systemPrompt.trim() || undefined,
          category: toOptionalCategory(personaForm.category),
          description: personaForm.description.trim() || undefined,
        })
      } else {
        await createAiPersona({
          personaCode: personaForm.personaCode.trim(),
          personaName: personaForm.personaName.trim(),
          systemPrompt: personaForm.systemPrompt.trim() || undefined,
          category: toOptionalCategory(personaForm.category),
          description: personaForm.description.trim() || undefined,
        })
      }
      setPersonaDialogOpen(false)
      await loadPersonas()
      setPersonaTab((prev) => ({ ...prev, successMessage: personaForm.id ? 'Persona 更新成功' : 'Persona 创建成功' }))
    } catch (error) {
      setPersonaDialogError(getErrorMessage(error))
    } finally {
      setPersonaSubmitting(false)
    }
  }

  const handlePersonaStatusToggle = async (persona: AiPersona) => {
    try {
      await updateAiPersonaStatus(persona.id, persona.status === 'ENABLED' ? 'DISABLED' : 'ENABLED')
      await loadPersonas()
      setPersonaTab((prev) => ({ ...prev, successMessage: 'Persona 状态已更新' }))
    } catch (error) {
      setPersonaTab((prev) => ({ ...prev, error: getErrorMessage(error) }))
    }
  }

  const openCreateReplyStyleDialog = () => {
    setReplyStyleDialogMode('create')
    setReplyStyleForm(emptyReplyStyleForm())
    setReplyStyleDialogError(null)
    setReplyStyleDialogOpen(true)
  }

  const openEditReplyStyleDialog = (style: AiReplyStyle) => {
    setReplyStyleDialogMode('edit')
    setReplyStyleForm({
      id: style.id,
      styleCode: style.styleCode,
      styleName: style.styleName,
      stylePrompt: style.stylePrompt,
      category: (style.category ?? '') as CategoryValue,
      description: style.description ?? '',
    })
    setReplyStyleDialogError(null)
    setReplyStyleDialogOpen(true)
  }

  const handleReplyStyleSubmit = async () => {
    if (!replyStyleForm.styleCode.trim() || !replyStyleForm.styleName.trim() || !replyStyleForm.stylePrompt.trim()) {
      setReplyStyleDialogError('请完整填写回复风格编码、名称和风格提示词。')
      return
    }
    setReplyStyleSubmitting(true)
    setReplyStyleDialogError(null)
    try {
      if (replyStyleForm.id) {
        await updateAiReplyStyle(replyStyleForm.id, {
          styleName: replyStyleForm.styleName.trim(),
          stylePrompt: replyStyleForm.stylePrompt.trim(),
          category: toOptionalCategory(replyStyleForm.category),
          description: replyStyleForm.description.trim() || undefined,
        })
      } else {
        await createAiReplyStyle({
          styleCode: replyStyleForm.styleCode.trim(),
          styleName: replyStyleForm.styleName.trim(),
          stylePrompt: replyStyleForm.stylePrompt.trim(),
          category: toOptionalCategory(replyStyleForm.category),
          description: replyStyleForm.description.trim() || undefined,
        })
      }
      setReplyStyleDialogOpen(false)
      await loadReplyStyles()
      setReplyStyleTab((prev) => ({ ...prev, successMessage: replyStyleForm.id ? '回复风格更新成功' : '回复风格创建成功' }))
    } catch (error) {
      setReplyStyleDialogError(getErrorMessage(error))
    } finally {
      setReplyStyleSubmitting(false)
    }
  }

  const handleReplyStyleStatusToggle = async (style: AiReplyStyle) => {
    try {
      await updateAiReplyStyleStatus(style.id, style.status === 'ENABLED' ? 'DISABLED' : 'ENABLED')
      await loadReplyStyles()
      setReplyStyleTab((prev) => ({ ...prev, successMessage: '回复风格状态已更新' }))
    } catch (error) {
      setReplyStyleTab((prev) => ({ ...prev, error: getErrorMessage(error) }))
    }
  }

  const openCreateToolDialog = () => {
    setToolForm(emptyToolForm())
    setToolDialogError(null)
    setToolDialogOpen(true)
  }

  const handleToolSubmit = async () => {
    if (!toolForm.toolCode.trim() || !toolForm.toolName.trim()) {
      setToolDialogError('请完整填写工具编码和名称。')
      return
    }
    if (toolForm.inputSchema.trim()) {
      try {
        JSON.parse(toolForm.inputSchema)
      } catch {
        setToolDialogError('inputSchema 必须是合法 JSON。')
        return
      }
    }
    setToolSubmitting(true)
    setToolDialogError(null)
    try {
      await createAiToolDefinition({
        toolCode: toolForm.toolCode.trim(),
        toolName: toolForm.toolName.trim(),
        riskLevel: toolForm.riskLevel,
        sideEffect: toolForm.sideEffect,
        inputSchema: toolForm.inputSchema.trim() || undefined,
        description: toolForm.description.trim() || undefined,
      })
      setToolDialogOpen(false)
      await loadTools()
      setToolTab((prev) => ({ ...prev, successMessage: '工具创建成功' }))
    } catch (error) {
      setToolDialogError(getErrorMessage(error))
    } finally {
      setToolSubmitting(false)
    }
  }

  const handleToolStatusToggle = async (tool: AiToolDefinition) => {
    try {
      await updateAiToolDefinitionStatus(tool.toolCode, tool.status === 'ENABLED' ? 'DISABLED' : 'ENABLED')
      await loadTools()
      setToolTab((prev) => ({ ...prev, successMessage: '工具状态已更新' }))
    } catch (error) {
      setToolTab((prev) => ({ ...prev, error: getErrorMessage(error) }))
    }
  }

  const renderAgentPanel = () => {
    if (agentTab.loading && !agentTab.loaded) {
      return <LoadingState />
    }

    return (
      <div className="space-y-4">
        {agentTab.error ? <AlertMessage message={agentTab.error} type="error" /> : null}
        {agentTab.successMessage ? <AlertMessage message={agentTab.successMessage} type="success" /> : null}
        <div className="flex items-center justify-between gap-3">
          <h2 className="text-lg font-semibold text-foreground">Agent 列表</h2>
          <button type="button" onClick={openCreateAgentDialog} className={primaryButtonClass}>
            <Plus className="h-3.5 w-3.5" />
            新增
          </button>
        </div>
        {agents.length === 0 ? (
          <EmptyState text="暂无 Agent 配置" />
        ) : (
          <SectionTable columns={['编码', '名称', 'Persona', '回复风格', '状态', '描述', '操作']}>
            {agents.map((agent) => (
              <tr key={agent.id} className="border-t border-border/70 align-top">
                <td className="px-4 py-3 text-foreground">{agent.agentCode}</td>
                <td className="px-4 py-3 text-foreground">{agent.agentName}</td>
                <td className="px-4 py-3 text-foreground">{personaNameMap.get(agent.personaId) ?? agent.personaId}</td>
                <td className="px-4 py-3 text-foreground">{agent.replyStyleId ? (replyStyleNameMap.get(agent.replyStyleId) ?? agent.replyStyleId) : '未设置'}</td>
                <td className="px-4 py-3"><StatusBadge status={agent.status} /></td>
                <td className="px-4 py-3 text-foreground">{agent.description || '-'}</td>
                <td className="px-4 py-3">
                  <div className="flex flex-wrap gap-2">
                    <button type="button" onClick={() => { void openEditAgentDialog(agent) }} className={secondaryButtonClass}>
                      <Pencil className="h-3.5 w-3.5" />
                      编辑
                    </button>
                    <button type="button" onClick={() => { void handleAgentStatusToggle(agent) }} className={secondaryButtonClass}>
                      状态切换
                    </button>
                  </div>
                </td>
              </tr>
            ))}
          </SectionTable>
        )}
      </div>
    )
  }

  const renderPersonaPanel = () => {
    if (personaTab.loading && !personaTab.loaded) {
      return <LoadingState />
    }

    return (
      <div className="space-y-4">
        {personaTab.error ? <AlertMessage message={personaTab.error} type="error" /> : null}
        {personaTab.successMessage ? <AlertMessage message={personaTab.successMessage} type="success" /> : null}
        <div className="flex items-center justify-between gap-3">
          <h2 className="text-lg font-semibold text-foreground">Persona 列表</h2>
          <button type="button" onClick={openCreatePersonaDialog} className={primaryButtonClass}>
            <Plus className="h-3.5 w-3.5" />
            新增
          </button>
        </div>
        {personas.length === 0 ? (
          <EmptyState text="暂无 Persona 配置" />
        ) : (
          <SectionTable columns={['编码', '名称', '分类', '状态', '描述', '操作']}>
            {personas.map((persona) => (
              <tr key={persona.id} className="border-t border-border/70 align-top">
                <td className="px-4 py-3 text-foreground">{persona.personaCode}</td>
                <td className="px-4 py-3 text-foreground">{persona.personaName}</td>
                <td className="px-4 py-3 text-foreground">{persona.category || '无'}</td>
                <td className="px-4 py-3"><StatusBadge status={persona.status} /></td>
                <td className="px-4 py-3 text-foreground">{persona.description || '-'}</td>
                <td className="px-4 py-3">
                  <div className="flex flex-wrap gap-2">
                    <button type="button" onClick={() => openEditPersonaDialog(persona)} className={secondaryButtonClass}>
                      <Pencil className="h-3.5 w-3.5" />
                      编辑
                    </button>
                    <button type="button" onClick={() => { void handlePersonaStatusToggle(persona) }} className={secondaryButtonClass}>
                      状态切换
                    </button>
                  </div>
                </td>
              </tr>
            ))}
          </SectionTable>
        )}
      </div>
    )
  }

  const renderReplyStylePanel = () => {
    if (replyStyleTab.loading && !replyStyleTab.loaded) {
      return <LoadingState />
    }

    return (
      <div className="space-y-4">
        {replyStyleTab.error ? <AlertMessage message={replyStyleTab.error} type="error" /> : null}
        {replyStyleTab.successMessage ? <AlertMessage message={replyStyleTab.successMessage} type="success" /> : null}
        <div className="flex items-center justify-between gap-3">
          <h2 className="text-lg font-semibold text-foreground">回复风格列表</h2>
          <button type="button" onClick={openCreateReplyStyleDialog} className={primaryButtonClass}>
            <Plus className="h-3.5 w-3.5" />
            新增
          </button>
        </div>
        {replyStyles.length === 0 ? (
          <EmptyState text="暂无回复风格配置" />
        ) : (
          <SectionTable columns={['编码', '名称', '分类', '状态', '描述', '操作']}>
            {replyStyles.map((style) => (
              <tr key={style.id} className="border-t border-border/70 align-top">
                <td className="px-4 py-3 text-foreground">{style.styleCode}</td>
                <td className="px-4 py-3 text-foreground">{style.styleName}</td>
                <td className="px-4 py-3 text-foreground">{style.category || '无'}</td>
                <td className="px-4 py-3"><StatusBadge status={style.status} /></td>
                <td className="px-4 py-3 text-foreground">{style.description || '-'}</td>
                <td className="px-4 py-3">
                  <div className="flex flex-wrap gap-2">
                    <button type="button" onClick={() => openEditReplyStyleDialog(style)} className={secondaryButtonClass}>
                      <Pencil className="h-3.5 w-3.5" />
                      编辑
                    </button>
                    <button type="button" onClick={() => { void handleReplyStyleStatusToggle(style) }} className={secondaryButtonClass}>
                      状态切换
                    </button>
                  </div>
                </td>
              </tr>
            ))}
          </SectionTable>
        )}
      </div>
    )
  }

  const renderToolPanel = () => {
    if (toolTab.loading && !toolTab.loaded) {
      return <LoadingState />
    }

    return (
      <div className="space-y-4">
        {toolTab.error ? <AlertMessage message={toolTab.error} type="error" /> : null}
        {toolTab.successMessage ? <AlertMessage message={toolTab.successMessage} type="success" /> : null}
        <div className="flex items-center justify-between gap-3">
          <h2 className="text-lg font-semibold text-foreground">工具列表</h2>
          <button type="button" onClick={openCreateToolDialog} className={primaryButtonClass}>
            <Plus className="h-3.5 w-3.5" />
            新增
          </button>
        </div>
        {tools.length === 0 ? (
          <EmptyState text="暂无工具配置" />
        ) : (
          <SectionTable columns={['编码', '名称', '风险等级', '副作用', '状态', '描述', '操作']}>
            {tools.map((tool) => (
              <tr key={tool.id} className="border-t border-border/70 align-top">
                <td className="px-4 py-3 text-foreground">{tool.toolCode}</td>
                <td className="px-4 py-3 text-foreground">{tool.toolName}</td>
                <td className="px-4 py-3 text-foreground">{tool.riskLevel}</td>
                <td className="px-4 py-3 text-foreground">{tool.sideEffect ? 'Yes' : 'No'}</td>
                <td className="px-4 py-3"><StatusBadge status={tool.status} /></td>
                <td className="px-4 py-3 text-foreground">{tool.description || '-'}</td>
                <td className="px-4 py-3">
                  <button type="button" onClick={() => { void handleToolStatusToggle(tool) }} className={secondaryButtonClass}>
                    状态切换
                  </button>
                </td>
              </tr>
            ))}
          </SectionTable>
        )}
      </div>
    )
  }

  return (
    <div className="space-y-6">
      <section className="rounded-2xl border border-border/80 bg-white p-6 shadow-sm">
        <div className="space-y-2">
          <div className="inline-flex items-center gap-2 rounded-full bg-brand-soft px-3 py-1 text-xs font-medium text-primary">
            <Settings className="h-3.5 w-3.5" />
            内部页面
          </div>
          <div>
            <h1 className="text-2xl font-semibold text-foreground">AI 配置管理</h1>
            <p className="mt-1 text-sm text-muted-foreground">管理 AI Agent、Persona、回复风格和工具定义</p>
          </div>
        </div>
      </section>

      <section className="rounded-2xl border border-border/80 bg-white p-6 shadow-sm">
        <div className="mb-6 flex flex-wrap gap-2">
          {TABS.map((tab) => (
            <TabButton key={tab.key} active={activeTab === tab.key} label={tab.label} onClick={() => setActiveTab(tab.key)} />
          ))}
        </div>

        {activeTab === 'agent' ? renderAgentPanel() : null}
        {activeTab === 'persona' ? renderPersonaPanel() : null}
        {activeTab === 'reply-style' ? renderReplyStylePanel() : null}
        {activeTab === 'tool' ? renderToolPanel() : null}
      </section>

      <AgentDialog
        open={agentDialogOpen}
        title={agentDialogMode === 'create' ? '新增 Agent' : '编辑 Agent'}
        form={agentForm}
        personas={personas}
        styles={replyStyles}
        tools={tools}
        saving={agentSubmitting}
        loadingGrants={agentGrantsLoading}
        error={agentDialogError}
        onClose={closeAgentDialog}
        onSubmit={() => { void handleAgentSubmit() }}
        onChange={setAgentForm}
      />

      <Dialog
        open={personaDialogOpen}
        onClose={() => { if (!personaSubmitting) setPersonaDialogOpen(false) }}
        title={personaDialogMode === 'create' ? '新增 Persona' : '编辑 Persona'}
        footer={(
          <>
            <button type="button" onClick={() => setPersonaDialogOpen(false)} className={secondaryButtonClass}>取消</button>
            <button type="button" onClick={() => { void handlePersonaSubmit() }} disabled={personaSubmitting} className={primaryButtonClass}>保存</button>
          </>
        )}
      >
        <div className="space-y-4">
          {personaDialogError ? <AlertMessage message={personaDialogError} type="error" /> : null}
          <Field label="Persona 编码">
            <input value={personaForm.personaCode} readOnly={Boolean(personaForm.id)} onChange={(e) => setPersonaForm((prev) => ({ ...prev, personaCode: e.target.value }))} className={`${baseInputClass} ${personaForm.id ? 'cursor-not-allowed bg-muted/40' : ''}`} />
          </Field>
          <Field label="Persona 名称">
            <input value={personaForm.personaName} onChange={(e) => setPersonaForm((prev) => ({ ...prev, personaName: e.target.value }))} className={baseInputClass} />
          </Field>
          <Field label="系统提示词">
            <textarea value={personaForm.systemPrompt} onChange={(e) => setPersonaForm((prev) => ({ ...prev, systemPrompt: e.target.value }))} rows={4} className={baseInputClass} />
          </Field>
          <Field label="分类">
            <select value={personaForm.category} onChange={(e) => setPersonaForm((prev) => ({ ...prev, category: e.target.value as CategoryValue }))} className={baseInputClass}>
              <option value="">无</option>
              <option value="SYS_PRESET">SYS_PRESET</option>
            </select>
          </Field>
          <Field label="描述">
            <textarea value={personaForm.description} onChange={(e) => setPersonaForm((prev) => ({ ...prev, description: e.target.value }))} rows={3} className={baseInputClass} />
          </Field>
        </div>
      </Dialog>

      <Dialog
        open={replyStyleDialogOpen}
        onClose={() => { if (!replyStyleSubmitting) setReplyStyleDialogOpen(false) }}
        title={replyStyleDialogMode === 'create' ? '新增回复风格' : '编辑回复风格'}
        footer={(
          <>
            <button type="button" onClick={() => setReplyStyleDialogOpen(false)} className={secondaryButtonClass}>取消</button>
            <button type="button" onClick={() => { void handleReplyStyleSubmit() }} disabled={replyStyleSubmitting} className={primaryButtonClass}>保存</button>
          </>
        )}
      >
        <div className="space-y-4">
          {replyStyleDialogError ? <AlertMessage message={replyStyleDialogError} type="error" /> : null}
          <Field label="风格编码">
            <input value={replyStyleForm.styleCode} readOnly={Boolean(replyStyleForm.id)} onChange={(e) => setReplyStyleForm((prev) => ({ ...prev, styleCode: e.target.value }))} className={`${baseInputClass} ${replyStyleForm.id ? 'cursor-not-allowed bg-muted/40' : ''}`} />
          </Field>
          <Field label="风格名称">
            <input value={replyStyleForm.styleName} onChange={(e) => setReplyStyleForm((prev) => ({ ...prev, styleName: e.target.value }))} className={baseInputClass} />
          </Field>
          <Field label="风格提示词">
            <textarea value={replyStyleForm.stylePrompt} onChange={(e) => setReplyStyleForm((prev) => ({ ...prev, stylePrompt: e.target.value }))} rows={4} className={baseInputClass} />
          </Field>
          <Field label="分类">
            <select value={replyStyleForm.category} onChange={(e) => setReplyStyleForm((prev) => ({ ...prev, category: e.target.value as CategoryValue }))} className={baseInputClass}>
              <option value="">无</option>
              <option value="SYS_PRESET">SYS_PRESET</option>
            </select>
          </Field>
          <Field label="描述">
            <textarea value={replyStyleForm.description} onChange={(e) => setReplyStyleForm((prev) => ({ ...prev, description: e.target.value }))} rows={3} className={baseInputClass} />
          </Field>
        </div>
      </Dialog>

      <Dialog
        open={toolDialogOpen}
        onClose={() => { if (!toolSubmitting) setToolDialogOpen(false) }}
        title="新增工具"
        footer={(
          <>
            <button type="button" onClick={() => setToolDialogOpen(false)} className={secondaryButtonClass}>取消</button>
            <button type="button" onClick={() => { void handleToolSubmit() }} disabled={toolSubmitting} className={primaryButtonClass}>保存</button>
          </>
        )}
      >
        <div className="space-y-4">
          {toolDialogError ? <AlertMessage message={toolDialogError} type="error" /> : null}
          <Field label="工具编码">
            <input value={toolForm.toolCode} onChange={(e) => setToolForm((prev) => ({ ...prev, toolCode: e.target.value }))} className={baseInputClass} />
          </Field>
          <Field label="工具名称">
            <input value={toolForm.toolName} onChange={(e) => setToolForm((prev) => ({ ...prev, toolName: e.target.value }))} className={baseInputClass} />
          </Field>
          <Field label="风险等级">
            <select value={toolForm.riskLevel} onChange={(e) => setToolForm((prev) => ({ ...prev, riskLevel: e.target.value as ToolFormState['riskLevel'] }))} className={baseInputClass}>
              <option value="LOW">LOW</option>
              <option value="MEDIUM">MEDIUM</option>
              <option value="HIGH">HIGH</option>
            </select>
          </Field>
          <label className="flex items-center gap-2 text-sm font-medium text-foreground">
            <input type="checkbox" checked={toolForm.sideEffect} onChange={(e) => setToolForm((prev) => ({ ...prev, sideEffect: e.target.checked }))} />
            有副作用
          </label>
          <Field label="输入 Schema (JSON)">
            <textarea value={toolForm.inputSchema} onChange={(e) => setToolForm((prev) => ({ ...prev, inputSchema: e.target.value }))} rows={4} className={baseInputClass} />
          </Field>
          <Field label="描述">
            <textarea value={toolForm.description} onChange={(e) => setToolForm((prev) => ({ ...prev, description: e.target.value }))} rows={3} className={baseInputClass} />
          </Field>
        </div>
      </Dialog>
    </div>
  )
}

export default InternalAiConfigView
