import { afterEach, describe, expect, it, vi } from 'vitest'
import {
  JuziAgentBindingRequestError,
  listAiModels,
  listAiProviders,
  listJuziAgentBindings,
  updateJuziAgentBinding,
} from './juziAgentBindingService'

const requestJsonMock = vi.hoisted(() => vi.fn())

vi.mock('./api', () => ({
  requestJson: requestJsonMock,
}))

describe('juziAgentBindingService', () => {
  afterEach(() => {
    vi.restoreAllMocks()
    requestJsonMock.mockReset()
  })

  it('should list juzi agent bindings', async () => {
    requestJsonMock.mockResolvedValue([
      { id: '1', tenantId: 'system', bindingId: 'binding-1', agentId: 'agent-1', agentName: '客服小助手', botNickName: '小翊客服', providerCode: 'openai', modelCode: 'gpt-4o', status: 'ACTIVE', description: 'desc', createdTime: '2026-04-24T10:00:00Z', updatedTime: '2026-04-24T11:00:00Z' },
    ])

    await expect(listJuziAgentBindings()).resolves.toEqual([
      { id: '1', tenantId: 'system', bindingId: 'binding-1', agentId: 'agent-1', agentName: '客服小助手', botNickName: '小翊客服', providerCode: 'openai', modelCode: 'gpt-4o', status: 'ACTIVE', description: 'desc', createdTime: '2026-04-24T10:00:00Z', updatedTime: '2026-04-24T11:00:00Z' },
    ])
    expect(requestJsonMock).toHaveBeenCalledWith('/api/v1/juzi/agent-bindings', expect.anything())
  })

  it('should update juzi agent binding with json body', async () => {
    requestJsonMock.mockResolvedValue({
      id: '1', tenantId: 'system', bindingId: 'binding-1', agentId: 'agent-1', agentName: '客服小助手', botNickName: '小翊客服', providerCode: 'openai', modelCode: 'gpt-4o', status: 'ACTIVE', description: 'new desc', createdTime: '2026-04-24T10:00:00Z', updatedTime: '2026-04-24T12:00:00Z',
    })

    await expect(updateJuziAgentBinding('binding-1', {
      agentId: 'agent-1',
      providerCode: 'openai',
      modelCode: 'gpt-4o',
      description: 'new desc',
    })).resolves.toEqual({
      id: '1', tenantId: 'system', bindingId: 'binding-1', agentId: 'agent-1', agentName: '客服小助手', botNickName: '小翊客服', providerCode: 'openai', modelCode: 'gpt-4o', status: 'ACTIVE', description: 'new desc', createdTime: '2026-04-24T10:00:00Z', updatedTime: '2026-04-24T12:00:00Z',
    })

    expect(requestJsonMock).toHaveBeenCalledWith('/api/v1/juzi/agent-bindings/binding-1', {
      method: 'PUT',
      body: JSON.stringify({ agentId: 'agent-1', providerCode: 'openai', modelCode: 'gpt-4o', description: 'new desc' }),
    })
  })

  it('should request provider and model lists', async () => {
    requestJsonMock
      .mockResolvedValueOnce([{ id: 'p1', providerCode: 'openai' }])
      .mockResolvedValueOnce([{ id: 'm1', providerCode: 'openai', modelCode: 'gpt-4o' }])

    await expect(listAiProviders()).resolves.toEqual([{ id: 'p1', providerCode: 'openai' }])
    await expect(listAiModels()).resolves.toEqual([{ id: 'm1', providerCode: 'openai', modelCode: 'gpt-4o' }])
  })

  it('should normalize null binding list to empty array', async () => {
    requestJsonMock.mockResolvedValue(null)
    await expect(listJuziAgentBindings()).resolves.toEqual([])
  })

  it('should wrap errors as JuziAgentBindingRequestError', async () => {
    const error = new Error('绑定不存在')
    Object.assign(error, { status: 200 })
    requestJsonMock.mockRejectedValue(error)

    await expect(updateJuziAgentBinding('binding-1', {
      agentId: 'agent-1',
      providerCode: 'openai',
      modelCode: 'gpt-4o',
      description: 'new desc',
    })).rejects.toMatchObject({
      name: 'JuziAgentBindingRequestError',
      message: '绑定不存在',
    })
  })
})
