import { requestJson } from './api'

export type IndustryKnowledgeItem = {
  id: string
  question: string
  answer: string
  keywords: string[]
  category: string
  enabled: boolean
  createdTime: string
  updatedTime: string
}

export type IndustryKnowledgeForm = {
  question: string
  answer: string
  keywords: string[]
  category: string
  enabled: boolean
}

export async function listIndustryKnowledge(): Promise<IndustryKnowledgeItem[]> {
  return requestJson<IndustryKnowledgeItem[] | null | undefined>('/api/admin/v1/industry-knowledge')
    .then((items) => Array.isArray(items) ? items : [])
}

export async function getIndustryKnowledge(knowledgeId: string): Promise<IndustryKnowledgeItem> {
  return requestJson<IndustryKnowledgeItem>(`/api/admin/v1/industry-knowledge/${knowledgeId}`)
}

export async function createIndustryKnowledge(form: IndustryKnowledgeForm): Promise<IndustryKnowledgeItem> {
  return requestJson<IndustryKnowledgeItem>('/api/admin/v1/industry-knowledge', {
    method: 'POST',
    body: JSON.stringify(form),
  })
}

export async function updateIndustryKnowledge(knowledgeId: string, form: IndustryKnowledgeForm): Promise<IndustryKnowledgeItem> {
  return requestJson<IndustryKnowledgeItem>(`/api/admin/v1/industry-knowledge/${knowledgeId}`, {
    method: 'PUT',
    body: JSON.stringify(form),
  })
}

export async function deleteIndustryKnowledge(knowledgeId: string): Promise<void> {
  await requestJson<void>(`/api/admin/v1/industry-knowledge/${knowledgeId}`, {
    method: 'DELETE',
  })
}
