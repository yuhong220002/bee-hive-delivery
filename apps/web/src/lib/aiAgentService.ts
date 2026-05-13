import { requestJson } from './api'

export type AiConfigStatus = 'ENABLED' | 'DISABLED'

export type AiAgent = {
  id: string
  tenantId: string
  agentCode: string
  agentName: string
  personaId: string
  replyStyleId: string | null
  status: AiConfigStatus
  description: string | null
  createdTime: string | null
  updatedTime: string | null
}

export type AiAgentToolGrant = {
  id: string
  tenantId: string
  agentId: string
  toolCode: string
  status: AiConfigStatus
  constraints: string | null
  description: string | null
  createdTime: string | null
  updatedTime: string | null
}

export type AiAgentToolGrantItem = {
  toolCode: string
  constraints?: string
  description?: string
}

function normalizeList<T>(items: T[] | null | undefined): T[] {
  return Array.isArray(items) ? items : []
}

export async function listAiAgents(): Promise<AiAgent[]> {
  return requestJson<AiAgent[] | null | undefined>('/api/v1/ai/agents')
    .then(normalizeList)
}

export async function getAiAgentById(agentId: string): Promise<AiAgent> {
  return requestJson<AiAgent>(`/api/v1/ai/agents/${agentId}`)
}

export async function createAiAgent(payload: {
  agentCode: string
  agentName: string
  personaId: string
  replyStyleId?: string
  description?: string
}): Promise<AiAgent> {
  return requestJson<AiAgent>('/api/v1/ai/agents', {
    method: 'POST',
    body: JSON.stringify(payload),
  })
}

export async function updateAiAgent(agentId: string, payload: {
  agentName?: string
  personaId?: string
  replyStyleId?: string
  clearReplyStyle?: boolean
  description?: string
}): Promise<AiAgent> {
  return requestJson<AiAgent>(`/api/v1/ai/agents/${agentId}`, {
    method: 'PUT',
    body: JSON.stringify(payload),
  })
}

export async function updateAiAgentStatus(agentId: string, status: 'ENABLED' | 'DISABLED'): Promise<AiAgent> {
  return requestJson<AiAgent>(`/api/v1/ai/agents/${agentId}/status`, {
    method: 'PATCH',
    body: JSON.stringify({ status }),
  })
}

export async function listAiAgentToolGrants(agentId: string): Promise<AiAgentToolGrant[]> {
  return requestJson<AiAgentToolGrant[] | null | undefined>(`/api/v1/ai/agents/${agentId}/tool-grants`)
    .then(normalizeList)
}

export async function replaceAiAgentToolGrants(agentId: string, grants: AiAgentToolGrantItem[]): Promise<AiAgentToolGrant[]> {
  return requestJson<AiAgentToolGrant[]>(`/api/v1/ai/agents/${agentId}/tool-grants`, {
    method: 'PUT',
    body: JSON.stringify({ grants }),
  })
}

export async function deleteAiAgentToolGrant(agentId: string, toolCode: string): Promise<void> {
  await requestJson<void>(`/api/v1/ai/agents/${agentId}/tool-grants/${toolCode}`, {
    method: 'DELETE',
  })
}
