import { requestJson } from './api'

export type AiToolDefinition = {
  id: string
  tenantId: string
  toolCode: string
  toolName: string
  riskLevel: string
  sideEffect: boolean
  inputSchema: string | null
  status: 'ENABLED' | 'DISABLED'
  description: string | null
  createdTime: string | null
  updatedTime: string | null
}

function normalizeList<T>(items: T[] | null | undefined): T[] {
  return Array.isArray(items) ? items : []
}

export async function listAiToolDefinitions(): Promise<AiToolDefinition[]> {
  return requestJson<AiToolDefinition[] | null | undefined>('/api/v1/ai/tools')
    .then(normalizeList)
}

export async function createAiToolDefinition(payload: {
  toolCode: string
  toolName: string
  riskLevel?: string
  sideEffect?: boolean
  inputSchema?: string
  description?: string
}): Promise<AiToolDefinition> {
  return requestJson<AiToolDefinition>('/api/v1/ai/tools', {
    method: 'POST',
    body: JSON.stringify(payload),
  })
}

export async function updateAiToolDefinitionStatus(toolCode: string, status: 'ENABLED' | 'DISABLED'): Promise<AiToolDefinition> {
  return requestJson<AiToolDefinition>(`/api/v1/ai/tools/${toolCode}/status`, {
    method: 'PATCH',
    body: JSON.stringify({ status }),
  })
}
