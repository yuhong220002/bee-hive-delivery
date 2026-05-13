import { requestJson as apiRequestJson } from './api'

export type JuziAgentBinding = {
  id: string
  tenantId: string
  bindingId: string
  agentId: string
  agentName: string | null
  botNickName: string | null
  providerCode: string
  modelCode: string
  status: string
  description: string
  createdTime: string
  updatedTime: string
}

export type AiProviderOption = {
  id: string
  providerCode: string
  status: string
}

export type AiModelOption = {
  id: string
  providerCode: string
  modelCode: string
}

export type JuziAgentBindingUpdatePayload = {
  agentId: string
  providerCode: string
  modelCode: string
  description: string
}

export class JuziAgentBindingRequestError extends Error {
  readonly status: number

  constructor(message: string, status: number) {
    super(message)
    this.name = 'JuziAgentBindingRequestError'
    this.status = status
  }
}

async function requestJson<T>(path: string, options: RequestInit = {}): Promise<T> {
  try {
    return await apiRequestJson<T>(path, options)
  } catch (error) {
    if (error instanceof Error) {
      throw new JuziAgentBindingRequestError(error.message, 'status' in error ? (error as { status: number }).status : 500)
    }
    throw new JuziAgentBindingRequestError('请求失败', 500)
  }
}

function normalizeList<T>(items: T[] | null | undefined) {
  return Array.isArray(items) ? items : []
}

export async function listJuziAgentBindings(): Promise<JuziAgentBinding[]> {
  return requestJson<JuziAgentBinding[] | null | undefined>('/api/v1/juzi/agent-bindings')
    .then(normalizeList)
}

export async function updateJuziAgentBinding(
  bindingId: string,
  payload: JuziAgentBindingUpdatePayload,
): Promise<JuziAgentBinding> {
  return requestJson<JuziAgentBinding>(`/api/v1/juzi/agent-bindings/${bindingId}`, {
    method: 'PUT',
    body: JSON.stringify(payload),
  })
}

export async function listAiProviders(): Promise<AiProviderOption[]> {
  return requestJson<AiProviderOption[] | null | undefined>('/api/v1/ai/providers')
    .then(normalizeList)
}

export async function listAiModels(): Promise<AiModelOption[]> {
  return requestJson<AiModelOption[] | null | undefined>('/api/v1/ai/models')
    .then(normalizeList)
}
