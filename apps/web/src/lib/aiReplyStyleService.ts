import { requestJson } from './api'

export type AiConfigStatus = 'ENABLED' | 'DISABLED'

export type AiReplyStyleCategory = 'SYS_PRESET'

export type AiReplyStyle = {
  id: string
  tenantId: string
  category: AiReplyStyleCategory | null
  styleCode: string
  styleName: string
  stylePrompt: string
  status: AiConfigStatus
  description: string | null
  createdTime: string | null
  updatedTime: string | null
}

export async function listAiReplyStyles(category?: AiReplyStyleCategory): Promise<AiReplyStyle[]> {
  const path = category
    ? `/api/v1/ai/reply-styles?category=${encodeURIComponent(category)}`
    : '/api/v1/ai/reply-styles'

  return requestJson<AiReplyStyle[] | null | undefined>(path)
    .then((styles) => Array.isArray(styles) ? styles : [])
}

export async function createAiReplyStyle(payload: {
  styleCode: string
  styleName: string
  stylePrompt: string
  category?: AiReplyStyleCategory
  description?: string
}): Promise<AiReplyStyle> {
  return requestJson<AiReplyStyle>('/api/v1/ai/reply-styles', {
    method: 'POST',
    body: JSON.stringify(payload),
  })
}

export async function getAiReplyStyleById(replyStyleId: string): Promise<AiReplyStyle> {
  return requestJson<AiReplyStyle>(`/api/v1/ai/reply-styles/${replyStyleId}`)
}

export async function updateAiReplyStyle(replyStyleId: string, payload: {
  styleName?: string
  stylePrompt?: string
  category?: AiReplyStyleCategory
  description?: string
}): Promise<AiReplyStyle> {
  return requestJson<AiReplyStyle>(`/api/v1/ai/reply-styles/${replyStyleId}`, {
    method: 'PUT',
    body: JSON.stringify(payload),
  })
}

export async function updateAiReplyStyleStatus(replyStyleId: string, status: 'ENABLED' | 'DISABLED'): Promise<AiReplyStyle> {
  return requestJson<AiReplyStyle>(`/api/v1/ai/reply-styles/${replyStyleId}/status`, {
    method: 'PATCH',
    body: JSON.stringify({ status }),
  })
}
