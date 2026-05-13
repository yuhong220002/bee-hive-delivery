import { afterEach, describe, expect, it, vi } from 'vitest'
import {
  createAiToolDefinition,
  listAiToolDefinitions,
  updateAiToolDefinitionStatus,
} from './aiToolDefinitionService'

const requestJsonMock = vi.hoisted(() => vi.fn())

vi.mock('./api', () => ({
  requestJson: requestJsonMock,
}))

describe('aiToolDefinitionService', () => {
  afterEach(() => {
    vi.restoreAllMocks()
    requestJsonMock.mockReset()
  })

  const toolDefinition = {
    id: 'tool-1',
    tenantId: 'system',
    toolCode: 'search',
    toolName: '搜索工具',
    riskLevel: 'LOW',
    sideEffect: false,
    inputSchema: '{"type":"object"}',
    status: 'ENABLED',
    description: '站内搜索',
    createdTime: '2026-04-20T10:00:00',
    updatedTime: '2026-04-20T10:00:00',
  } as const

  it('should normalize null tool definitions to empty array', async () => {
    requestJsonMock.mockResolvedValue(null)
    await expect(listAiToolDefinitions()).resolves.toEqual([])
  })

  it('should list tool definitions from correct endpoint', async () => {
    requestJsonMock.mockResolvedValue([toolDefinition])

    await expect(listAiToolDefinitions()).resolves.toEqual([toolDefinition])
    expect(requestJsonMock).toHaveBeenCalledWith('/api/v1/ai/tools')
  })

  it('should create tool definition with correct payload', async () => {
    requestJsonMock.mockResolvedValue(toolDefinition)

    const payload = {
      toolCode: 'search',
      toolName: '搜索工具',
      riskLevel: 'LOW',
      sideEffect: false,
      inputSchema: '{"type":"object"}',
      description: '站内搜索',
    }

    await expect(createAiToolDefinition(payload)).resolves.toEqual(toolDefinition)
    expect(requestJsonMock).toHaveBeenCalledWith('/api/v1/ai/tools', {
      method: 'POST',
      body: JSON.stringify(payload),
    })
  })

  it('should update tool definition status with patch request', async () => {
    requestJsonMock.mockResolvedValue({ ...toolDefinition, status: 'DISABLED' })

    await updateAiToolDefinitionStatus('search', 'DISABLED')
    expect(requestJsonMock).toHaveBeenCalledWith('/api/v1/ai/tools/search/status', {
      method: 'PATCH',
      body: JSON.stringify({ status: 'DISABLED' }),
    })
  })

  it('should propagate requestJson errors', async () => {
    requestJsonMock.mockRejectedValue(new Error('tool definition request failed'))

    await expect(listAiToolDefinitions()).rejects.toThrow('tool definition request failed')
    await expect(createAiToolDefinition({ toolCode: 'search', toolName: '搜索工具' })).rejects.toThrow('tool definition request failed')
    await expect(updateAiToolDefinitionStatus('search', 'DISABLED')).rejects.toThrow('tool definition request failed')
  })
})
