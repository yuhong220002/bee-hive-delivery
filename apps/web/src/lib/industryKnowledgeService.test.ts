import { afterEach, describe, expect, it, vi } from 'vitest'
import {
  createIndustryKnowledge,
  deleteIndustryKnowledge,
  listIndustryKnowledge,
  updateIndustryKnowledge,
} from './industryKnowledgeService'

const requestJsonMock = vi.hoisted(() => vi.fn())

vi.mock('./api', () => ({
  requestJson: requestJsonMock,
}))

describe('industryKnowledgeService', () => {
  afterEach(() => {
    vi.restoreAllMocks()
    requestJsonMock.mockReset()
  })

  it('should treat missing knowledge list data as empty array', async () => {
    requestJsonMock.mockResolvedValue(null)
    await expect(listIndustryKnowledge()).resolves.toEqual([])
  })

  it('should send create request with correct payload', async () => {
    requestJsonMock.mockResolvedValue({
      id: 'knowledge-1',
      question: '问题',
      answer: '回答',
      createdTime: '2026-04-19 10:00:00',
      updatedTime: '2026-04-19 10:00:00',
    })

    await createIndustryKnowledge({ question: '问题', answer: '回答', keywords: [], category: '通用', enabled: true })

    expect(requestJsonMock).toHaveBeenCalledWith('/api/admin/v1/industry-knowledge', {
      method: 'POST',
      body: JSON.stringify({ question: '问题', answer: '回答' }),
    })
  })

  it('should send update request with expected payload', async () => {
    requestJsonMock.mockResolvedValue({
      id: 'knowledge-1',
      question: '新问题',
      answer: '新回答',
      createdTime: '2026-04-19 10:00:00',
      updatedTime: '2026-04-19 10:01:00',
    })

    await updateIndustryKnowledge('knowledge-1', { question: '新问题', answer: '新回答', keywords: [], category: '通用', enabled: true })

    expect(requestJsonMock).toHaveBeenCalledWith('/api/admin/v1/industry-knowledge/knowledge-1', {
      method: 'PUT',
      body: JSON.stringify({ question: '新问题', answer: '新回答' }),
    })
  })

  it('should send delete request', async () => {
    requestJsonMock.mockResolvedValue(undefined)

    await deleteIndustryKnowledge('knowledge-1')

    expect(requestJsonMock).toHaveBeenCalledWith('/api/admin/v1/industry-knowledge/knowledge-1', {
      method: 'DELETE',
    })
  })

  it('should propagate requestJson errors', async () => {
    requestJsonMock.mockRejectedValue(new Error('问题不能为空'))
    await expect(createIndustryKnowledge({ question: '', answer: '回答', keywords: [], category: '通用', enabled: true })).rejects.toThrow('问题不能为空')
  })
})
