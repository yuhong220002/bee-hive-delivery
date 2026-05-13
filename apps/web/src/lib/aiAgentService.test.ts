import { afterEach, describe, expect, it, vi } from 'vitest'
import {
  createAiAgent,
  deleteAiAgentToolGrant,
  getAiAgentById,
  listAiAgentToolGrants,
  listAiAgents,
  replaceAiAgentToolGrants,
  updateAiAgent,
  updateAiAgentStatus,
} from './aiAgentService'

const requestJsonMock = vi.hoisted(() => vi.fn())

vi.mock('./api', () => ({
  requestJson: requestJsonMock,
}))

describe('aiAgentService', () => {
  afterEach(() => {
    vi.restoreAllMocks()
    requestJsonMock.mockReset()
  })

  const agent = {
    id: 'agent-1',
    tenantId: 'system',
    agentCode: 'assistant-agent',
    agentName: '助理 Agent',
    personaId: 'persona-1',
    replyStyleId: 'style-1',
    status: 'ENABLED',
    description: '默认 Agent',
    createdTime: '2026-04-20T10:00:00',
    updatedTime: '2026-04-20T10:00:00',
  } as const

  const grant = {
    id: 'grant-1',
    tenantId: 'system',
    agentId: 'agent-1',
    toolCode: 'search',
    status: 'ENABLED',
    constraints: '{"scope":"all"}',
    description: '搜索工具授权',
    createdTime: '2026-04-20T10:00:00',
    updatedTime: '2026-04-20T10:00:00',
  } as const

  it('should normalize null agent list to empty array', async () => {
    requestJsonMock.mockResolvedValue(null)
    await expect(listAiAgents()).resolves.toEqual([])
  })

  it('should normalize undefined tool grants to empty array', async () => {
    requestJsonMock.mockResolvedValue(undefined)
    await expect(listAiAgentToolGrants('agent-1')).resolves.toEqual([])
  })

  it('should fetch agents list from correct endpoint', async () => {
    requestJsonMock.mockResolvedValue([agent])

    await expect(listAiAgents()).resolves.toEqual([agent])
    expect(requestJsonMock).toHaveBeenCalledWith('/api/v1/ai/agents')
  })

  it('should fetch agent by id', async () => {
    requestJsonMock.mockResolvedValue(agent)

    await expect(getAiAgentById('agent-1')).resolves.toEqual(agent)
    expect(requestJsonMock).toHaveBeenCalledWith('/api/v1/ai/agents/agent-1')
  })

  it('should create agent with correct payload', async () => {
    requestJsonMock.mockResolvedValue(agent)

    const payload = {
      agentCode: 'assistant-agent',
      agentName: '助理 Agent',
      personaId: 'persona-1',
      replyStyleId: 'style-1',
      description: '默认 Agent',
    }

    await expect(createAiAgent(payload)).resolves.toEqual(agent)
    expect(requestJsonMock).toHaveBeenCalledWith('/api/v1/ai/agents', {
      method: 'POST',
      body: JSON.stringify(payload),
    })
  })

  it('should update agent with correct payload', async () => {
    requestJsonMock.mockResolvedValue({ ...agent, agentName: '新 Agent' })

    const payload = {
      agentName: '新 Agent',
      personaId: 'persona-2',
      replyStyleId: 'style-2',
      clearReplyStyle: false,
      description: '已更新',
    }

    await updateAiAgent('agent-1', payload)
    expect(requestJsonMock).toHaveBeenCalledWith('/api/v1/ai/agents/agent-1', {
      method: 'PUT',
      body: JSON.stringify(payload),
    })
  })

  it('should update agent status with patch request', async () => {
    requestJsonMock.mockResolvedValue({ ...agent, status: 'DISABLED' })

    await updateAiAgentStatus('agent-1', 'DISABLED')
    expect(requestJsonMock).toHaveBeenCalledWith('/api/v1/ai/agents/agent-1/status', {
      method: 'PATCH',
      body: JSON.stringify({ status: 'DISABLED' }),
    })
  })

  it('should fetch tool grants list from correct endpoint', async () => {
    requestJsonMock.mockResolvedValue([grant])

    await expect(listAiAgentToolGrants('agent-1')).resolves.toEqual([grant])
    expect(requestJsonMock).toHaveBeenCalledWith('/api/v1/ai/agents/agent-1/tool-grants')
  })

  it('should replace tool grants with put request', async () => {
    requestJsonMock.mockResolvedValue([grant])

    const grants = [
      {
        toolCode: 'search',
        constraints: '{"scope":"all"}',
        description: '搜索工具授权',
      },
    ]

    await expect(replaceAiAgentToolGrants('agent-1', grants)).resolves.toEqual([grant])
    expect(requestJsonMock).toHaveBeenCalledWith('/api/v1/ai/agents/agent-1/tool-grants', {
      method: 'PUT',
      body: JSON.stringify({ grants }),
    })
  })

  it('should delete tool grant with delete request', async () => {
    requestJsonMock.mockResolvedValue(undefined)

    await expect(deleteAiAgentToolGrant('agent-1', 'search')).resolves.toBeUndefined()
    expect(requestJsonMock).toHaveBeenCalledWith('/api/v1/ai/agents/agent-1/tool-grants/search', {
      method: 'DELETE',
    })
  })

  it('should propagate requestJson errors', async () => {
    requestJsonMock.mockRejectedValue(new Error('agent request failed'))

    await expect(listAiAgents()).rejects.toThrow('agent request failed')
    await expect(getAiAgentById('agent-1')).rejects.toThrow('agent request failed')
    await expect(createAiAgent({ agentCode: 'assistant-agent', agentName: '助理 Agent', personaId: 'persona-1' })).rejects.toThrow('agent request failed')
    await expect(updateAiAgent('agent-1', { agentName: '新 Agent' })).rejects.toThrow('agent request failed')
    await expect(updateAiAgentStatus('agent-1', 'DISABLED')).rejects.toThrow('agent request failed')
    await expect(listAiAgentToolGrants('agent-1')).rejects.toThrow('agent request failed')
    await expect(replaceAiAgentToolGrants('agent-1', [{ toolCode: 'search' }])).rejects.toThrow('agent request failed')
    await expect(deleteAiAgentToolGrant('agent-1', 'search')).rejects.toThrow('agent request failed')
  })
})
