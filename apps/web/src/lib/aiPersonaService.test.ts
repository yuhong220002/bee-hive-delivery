import { afterEach, describe, expect, it, vi } from 'vitest'
import {
  createAiPersona,
  getAiPersonaById,
  getAiPersonas,
  updateAiPersona,
  updateAiPersonaStatus,
} from './aiPersonaService'

type CreateAiPersonaPayload = Parameters<typeof createAiPersona>[0]
type UpdateAiPersonaPayload = Parameters<typeof updateAiPersona>[1]

const requestJsonMock = vi.hoisted(() => vi.fn())

vi.mock('./api', () => ({
  requestJson: requestJsonMock,
}))

describe('aiPersonaService', () => {
  afterEach(() => {
    vi.restoreAllMocks()
    requestJsonMock.mockReset()
  })

  const persona = {
    id: 'persona-1',
    tenantId: 'system',
    personaCode: 'assistant',
    personaName: '系统助手',
    category: 'SYS_PRESET',
    systemPrompt: 'help users',
    temperature: 0.8,
    maxTokens: 1024,
    maxHistoryMessages: 10,
    status: 'ENABLED',
    description: '默认角色',
    createdTime: '2026-04-20T10:00:00',
    updatedTime: '2026-04-20T10:00:00',
  } as const

  it('should fetch personas with category query when provided', async () => {
    requestJsonMock.mockResolvedValue([persona])

    const result = await getAiPersonas('SYS_PRESET')

    expect(requestJsonMock).toHaveBeenCalledWith('/api/v1/ai/personas?category=SYS_PRESET')
    expect(result).toHaveLength(1)
    expect(result[0].category).toBe('SYS_PRESET')
  })

  it('should keep base personas url when category is omitted', async () => {
    requestJsonMock.mockResolvedValue([])

    await expect(getAiPersonas()).resolves.toEqual([])
    expect(requestJsonMock).toHaveBeenCalledWith('/api/v1/ai/personas')
  })

  it('should normalize null persona payload to empty list', async () => {
    requestJsonMock.mockResolvedValue(null)
    await expect(getAiPersonas('SYS_PRESET')).resolves.toEqual([])
  })

  it('should normalize missing persona payload to empty list', async () => {
    requestJsonMock.mockResolvedValue(undefined)
    await expect(getAiPersonas('SYS_PRESET')).resolves.toEqual([])
  })

  it('should propagate error from requestJson', async () => {
    requestJsonMock.mockRejectedValue(new Error('登录状态已失效，请重新登录'))
    await expect(getAiPersonas()).rejects.toThrow('登录状态已失效，请重新登录')
  })

  describe('mutations and detail queries', () => {
    it('should create persona with correct payload', async () => {
      requestJsonMock.mockResolvedValue(persona)

      const payload: CreateAiPersonaPayload = {
        personaCode: 'assistant',
        personaName: '系统助手',
        systemPrompt: 'help users',
        temperature: 0.8,
        maxTokens: 1024,
        maxHistoryMessages: 10,
        category: 'SYS_PRESET',
        description: '默认角色',
      }

      await expect(createAiPersona(payload)).resolves.toEqual(persona)
      expect(requestJsonMock).toHaveBeenCalledWith('/api/v1/ai/personas', {
        method: 'POST',
        body: JSON.stringify(payload),
      })
    })

    it('should omit category when persona is uncategorized', async () => {
      requestJsonMock.mockResolvedValue({ ...persona, category: null })

      const payload = {
        personaCode: 'assistant',
        personaName: '系统助手',
        description: '默认角色',
      }

      await createAiPersona(payload)
      expect(requestJsonMock).toHaveBeenCalledWith('/api/v1/ai/personas', {
        method: 'POST',
        body: JSON.stringify(payload),
      })
    })

    it('should fetch persona by id', async () => {
      requestJsonMock.mockResolvedValue(persona)

      await expect(getAiPersonaById('persona-1')).resolves.toEqual(persona)
      expect(requestJsonMock).toHaveBeenCalledWith('/api/v1/ai/personas/persona-1')
    })

    it('should update persona with correct payload', async () => {
      requestJsonMock.mockResolvedValue({ ...persona, personaName: '新助手' })

      const payload: UpdateAiPersonaPayload = {
        personaName: '新助手',
        systemPrompt: 'new prompt',
        temperature: 0.6,
        maxTokens: 2048,
        maxHistoryMessages: 20,
        category: 'SYS_PRESET',
        description: '已更新',
      }

      await updateAiPersona('persona-1', payload)
      expect(requestJsonMock).toHaveBeenCalledWith('/api/v1/ai/personas/persona-1', {
        method: 'PUT',
        body: JSON.stringify(payload),
      })
    })

    it('should omit category when updating persona to uncategorized payload', async () => {
      requestJsonMock.mockResolvedValue({ ...persona, category: null })

      const payload = {
        personaName: '新助手',
        description: '已更新',
      }

      await updateAiPersona('persona-1', payload)
      expect(requestJsonMock).toHaveBeenCalledWith('/api/v1/ai/personas/persona-1', {
        method: 'PUT',
        body: JSON.stringify(payload),
      })
    })

    it('should update persona status with patch request', async () => {
      requestJsonMock.mockResolvedValue({ ...persona, status: 'DISABLED' })

      await updateAiPersonaStatus('persona-1', 'DISABLED')
      expect(requestJsonMock).toHaveBeenCalledWith('/api/v1/ai/personas/persona-1/status', {
        method: 'PATCH',
        body: JSON.stringify({ status: 'DISABLED' }),
      })
    })

    it('should propagate requestJson errors for new functions', async () => {
      requestJsonMock.mockRejectedValue(new Error('persona request failed'))

      await expect(createAiPersona({
        personaCode: 'assistant',
        personaName: '系统助手',
        category: 'SYS_PRESET',
      })).rejects.toThrow('persona request failed')
      await expect(getAiPersonaById('persona-1')).rejects.toThrow('persona request failed')
      await expect(updateAiPersona('persona-1', { personaName: '新助手' })).rejects.toThrow('persona request failed')
      await expect(updateAiPersonaStatus('persona-1', 'DISABLED')).rejects.toThrow('persona request failed')
    })
  })
})
