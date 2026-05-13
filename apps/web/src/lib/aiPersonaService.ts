import { requestJson } from './api'

export type AiPersonaStatus = 'ENABLED' | 'DISABLED'

export type AiPersonaCategory = 'SYS_PRESET'

export type AiPersona = {
  id: string
  tenantId: string
  personaCode: string
  personaName: string
  category: AiPersonaCategory | null
  systemPrompt: string | null
  temperature: number | null
  maxTokens: number | null
  maxHistoryMessages: number | null
  status: AiPersonaStatus
  description: string | null
  createdTime: string | null
  updatedTime: string | null
}

export async function getAiPersonas(category?: AiPersonaCategory): Promise<AiPersona[]> {
  const path = category
    ? `/api/v1/ai/personas?category=${encodeURIComponent(category)}`
    : '/api/v1/ai/personas'

  return requestJson<AiPersona[] | null | undefined>(path)
    .then((personas) => Array.isArray(personas) ? personas : [])
}

export async function createAiPersona(payload: {
  personaCode: string
  personaName: string
  systemPrompt?: string
  temperature?: number
  maxTokens?: number
  maxHistoryMessages?: number
  category?: AiPersonaCategory
  description?: string
}): Promise<AiPersona> {
  return requestJson<AiPersona>('/api/v1/ai/personas', {
    method: 'POST',
    body: JSON.stringify(payload),
  })
}

export async function getAiPersonaById(personaId: string): Promise<AiPersona> {
  return requestJson<AiPersona>(`/api/v1/ai/personas/${personaId}`)
}

export async function updateAiPersona(personaId: string, payload: {
  personaName?: string
  systemPrompt?: string
  temperature?: number
  maxTokens?: number
  maxHistoryMessages?: number
  category?: AiPersonaCategory
  description?: string
}): Promise<AiPersona> {
  return requestJson<AiPersona>(`/api/v1/ai/personas/${personaId}`, {
    method: 'PUT',
    body: JSON.stringify(payload),
  })
}

export async function updateAiPersonaStatus(personaId: string, status: 'ENABLED' | 'DISABLED'): Promise<AiPersona> {
  return requestJson<AiPersona>(`/api/v1/ai/personas/${personaId}/status`, {
    method: 'PATCH',
    body: JSON.stringify({ status }),
  })
}
