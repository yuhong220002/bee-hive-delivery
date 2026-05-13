import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import InternalAiConfigView from './InternalAiConfigView'

const {
  mockListAiAgents,
  mockCreateAiAgent,
  mockUpdateAiAgent,
  mockUpdateAiAgentStatus,
  mockListAiAgentToolGrants,
  mockReplaceAiAgentToolGrants,
  mockGetAiPersonas,
  mockCreateAiPersona,
  mockUpdateAiPersona,
  mockUpdateAiPersonaStatus,
  mockListAiReplyStyles,
  mockCreateAiReplyStyle,
  mockUpdateAiReplyStyle,
  mockUpdateAiReplyStyleStatus,
  mockListAiToolDefinitions,
  mockCreateAiToolDefinition,
  mockUpdateAiToolDefinitionStatus,
} = vi.hoisted(() => ({
  mockListAiAgents: vi.fn(),
  mockCreateAiAgent: vi.fn(),
  mockUpdateAiAgent: vi.fn(),
  mockUpdateAiAgentStatus: vi.fn(),
  mockListAiAgentToolGrants: vi.fn(),
  mockReplaceAiAgentToolGrants: vi.fn(),
  mockGetAiPersonas: vi.fn(),
  mockCreateAiPersona: vi.fn(),
  mockUpdateAiPersona: vi.fn(),
  mockUpdateAiPersonaStatus: vi.fn(),
  mockListAiReplyStyles: vi.fn(),
  mockCreateAiReplyStyle: vi.fn(),
  mockUpdateAiReplyStyle: vi.fn(),
  mockUpdateAiReplyStyleStatus: vi.fn(),
  mockListAiToolDefinitions: vi.fn(),
  mockCreateAiToolDefinition: vi.fn(),
  mockUpdateAiToolDefinitionStatus: vi.fn(),
}))

vi.mock('@/lib/aiAgentService', async () => {
  const actual = await vi.importActual<typeof import('@/lib/aiAgentService')>('@/lib/aiAgentService')
  return {
    ...actual,
    listAiAgents: mockListAiAgents,
    createAiAgent: mockCreateAiAgent,
    updateAiAgent: mockUpdateAiAgent,
    updateAiAgentStatus: mockUpdateAiAgentStatus,
    listAiAgentToolGrants: mockListAiAgentToolGrants,
    replaceAiAgentToolGrants: mockReplaceAiAgentToolGrants,
  }
})

vi.mock('@/lib/aiPersonaService', async () => {
  const actual = await vi.importActual<typeof import('@/lib/aiPersonaService')>('@/lib/aiPersonaService')
  return {
    ...actual,
    getAiPersonas: mockGetAiPersonas,
    createAiPersona: mockCreateAiPersona,
    updateAiPersona: mockUpdateAiPersona,
    updateAiPersonaStatus: mockUpdateAiPersonaStatus,
  }
})

vi.mock('@/lib/aiReplyStyleService', async () => {
  const actual = await vi.importActual<typeof import('@/lib/aiReplyStyleService')>('@/lib/aiReplyStyleService')
  return {
    ...actual,
    listAiReplyStyles: mockListAiReplyStyles,
    createAiReplyStyle: mockCreateAiReplyStyle,
    updateAiReplyStyle: mockUpdateAiReplyStyle,
    updateAiReplyStyleStatus: mockUpdateAiReplyStyleStatus,
  }
})

vi.mock('@/lib/aiToolDefinitionService', async () => {
  const actual = await vi.importActual<typeof import('@/lib/aiToolDefinitionService')>('@/lib/aiToolDefinitionService')
  return {
    ...actual,
    listAiToolDefinitions: mockListAiToolDefinitions,
    createAiToolDefinition: mockCreateAiToolDefinition,
    updateAiToolDefinitionStatus: mockUpdateAiToolDefinitionStatus,
  }
})

const agents = [
  {
    id: 'agent-1',
    tenantId: 'system',
    agentCode: 'customer-service',
    agentName: '客服 Agent',
    personaId: 'persona-1',
    replyStyleId: 'style-1',
    status: 'ENABLED',
    description: 'agent desc',
    createdTime: null,
    updatedTime: null,
  },
]

const personas = [
  {
    id: 'persona-1',
    tenantId: 'system',
    personaCode: 'assistant',
    personaName: '客服人格',
    category: 'SYS_PRESET',
    systemPrompt: 'prompt',
    temperature: null,
    maxTokens: null,
    maxHistoryMessages: null,
    status: 'ENABLED',
    description: 'persona desc',
    createdTime: null,
    updatedTime: null,
  },
]

const replyStyles = [
  {
    id: 'style-1',
    tenantId: 'system',
    styleCode: 'warm',
    styleName: '温暖风格',
    stylePrompt: 'style prompt',
    category: 'SYS_PRESET',
    status: 'ENABLED',
    description: 'style desc',
    createdTime: null,
    updatedTime: null,
  },
]

const tools = [
  {
    id: 'tool-1',
    tenantId: 'system',
    toolCode: 'search_docs',
    toolName: '文档检索',
    riskLevel: 'LOW',
    sideEffect: false,
    inputSchema: null,
    status: 'ENABLED',
    description: 'tool desc',
    createdTime: null,
    updatedTime: null,
  },
]

function setDefaultMocks() {
  mockListAiAgents.mockResolvedValue(agents)
  mockCreateAiAgent.mockResolvedValue(agents[0])
  mockUpdateAiAgent.mockResolvedValue(agents[0])
  mockUpdateAiAgentStatus.mockResolvedValue(agents[0])
  mockListAiAgentToolGrants.mockResolvedValue([])
  mockReplaceAiAgentToolGrants.mockResolvedValue([])
  mockGetAiPersonas.mockResolvedValue(personas)
  mockCreateAiPersona.mockResolvedValue(personas[0])
  mockUpdateAiPersona.mockResolvedValue(personas[0])
  mockUpdateAiPersonaStatus.mockResolvedValue(personas[0])
  mockListAiReplyStyles.mockResolvedValue(replyStyles)
  mockCreateAiReplyStyle.mockResolvedValue(replyStyles[0])
  mockUpdateAiReplyStyle.mockResolvedValue(replyStyles[0])
  mockUpdateAiReplyStyleStatus.mockResolvedValue(replyStyles[0])
  mockListAiToolDefinitions.mockResolvedValue(tools)
  mockCreateAiToolDefinition.mockResolvedValue(tools[0])
  mockUpdateAiToolDefinitionStatus.mockResolvedValue(tools[0])
}

async function renderLoadedView() {
  render(<InternalAiConfigView />)
  await waitFor(() => {
    expect(screen.getByText('客服 Agent')).toBeTruthy()
  })
}

describe('InternalAiConfigView', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    setDefaultMocks()
  })

  afterEach(() => {
    cleanup()
  })

  it('renders header and four tabs', async () => {
    await renderLoadedView()

    expect(screen.getByText('AI 配置管理')).toBeTruthy()
    expect(screen.getByRole('button', { name: 'Agent' })).toBeTruthy()
    expect(screen.getByRole('button', { name: 'Persona' })).toBeTruthy()
    expect(screen.getByRole('button', { name: '回复风格' })).toBeTruthy()
    expect(screen.getByRole('button', { name: '工具' })).toBeTruthy()
  })

  it('clicking each tab shows the correct panel', async () => {
    await renderLoadedView()

    expect(screen.getByText('Agent 列表')).toBeTruthy()

    fireEvent.click(screen.getByRole('button', { name: 'Persona' }))
    await waitFor(() => {
      expect(screen.getByText('Persona 列表')).toBeTruthy()
      expect(screen.getByText('客服人格')).toBeTruthy()
    })

    fireEvent.click(screen.getByRole('button', { name: '回复风格' }))
    await waitFor(() => {
      expect(screen.getByText('回复风格列表')).toBeTruthy()
      expect(screen.getByText('温暖风格')).toBeTruthy()
    })

    fireEvent.click(screen.getByRole('button', { name: '工具' }))
    await waitFor(() => {
      expect(screen.getByText('工具列表')).toBeTruthy()
      expect(screen.getByText('文档检索')).toBeTruthy()
    })
  })

  it('agent tab shows add button and opens create dialog', async () => {
    await renderLoadedView()

    fireEvent.click(screen.getByRole('button', { name: /^新增$/ }))

    await waitFor(() => {
      expect(screen.getByText('新增 Agent')).toBeTruthy()
    })
  })

  it('loads data from the correct services when tabs are activated', async () => {
    await renderLoadedView()

    expect(mockListAiAgents).toHaveBeenCalledTimes(1)
    expect(mockGetAiPersonas).toHaveBeenCalledTimes(1)
    expect(mockListAiReplyStyles).toHaveBeenCalledTimes(1)
    expect(mockListAiToolDefinitions).toHaveBeenCalledTimes(1)

    fireEvent.click(screen.getByRole('button', { name: 'Persona' }))
    await waitFor(() => {
      expect(mockGetAiPersonas).toHaveBeenCalledTimes(2)
    })

    fireEvent.click(screen.getByRole('button', { name: '回复风格' }))
    await waitFor(() => {
      expect(mockListAiReplyStyles).toHaveBeenCalledTimes(2)
    })

    fireEvent.click(screen.getByRole('button', { name: '工具' }))
    await waitFor(() => {
      expect(mockListAiToolDefinitions).toHaveBeenCalledTimes(2)
    })
  })

  it('shows loading state', () => {
    mockListAiAgents.mockReturnValue(new Promise(() => {}))
    mockGetAiPersonas.mockReturnValue(new Promise(() => {}))
    mockListAiReplyStyles.mockReturnValue(new Promise(() => {}))
    mockListAiToolDefinitions.mockReturnValue(new Promise(() => {}))

    render(<InternalAiConfigView />)

    expect(screen.getByText('正在加载数据...')).toBeTruthy()
  })

  it('shows error state', async () => {
    mockListAiAgents.mockRejectedValue(new Error('获取 Agent 失败'))

    render(<InternalAiConfigView />)

    await waitFor(() => {
      expect(screen.getByRole('alert').textContent).toContain('获取 Agent 失败')
    })
  })

  it('persona create omits category when selecting 无', async () => {
    await renderLoadedView()

    fireEvent.click(screen.getByRole('button', { name: 'Persona' }))
    await waitFor(() => {
      expect(screen.getByText('Persona 列表')).toBeTruthy()
    })

    fireEvent.click(screen.getByRole('button', { name: /^新增$/ }))

    await waitFor(() => {
      expect(screen.getByText('新增 Persona')).toBeTruthy()
    })

    fireEvent.change(screen.getByLabelText('Persona 编码'), { target: { value: 'uncategorized-persona' } })
    fireEvent.change(screen.getByLabelText('Persona 名称'), { target: { value: '未分类人格' } })
    fireEvent.change(screen.getByLabelText('系统提示词'), { target: { value: 'prompt' } })
    fireEvent.change(screen.getByLabelText('分类'), { target: { value: '' } })
    fireEvent.click(screen.getByRole('button', { name: '保存' }))

    await waitFor(() => {
      expect(mockCreateAiPersona).toHaveBeenCalledWith({
        personaCode: 'uncategorized-persona',
        personaName: '未分类人格',
        systemPrompt: 'prompt',
        category: undefined,
        description: undefined,
      })
    })
  })

  it('reply style update omits category when selecting 无', async () => {
    await renderLoadedView()

    fireEvent.click(screen.getByRole('button', { name: '回复风格' }))
    await waitFor(() => {
      expect(screen.getByText('回复风格列表')).toBeTruthy()
    })

    fireEvent.click(screen.getAllByRole('button', { name: '编辑' })[0])

    await waitFor(() => {
      expect(screen.getByText('编辑回复风格')).toBeTruthy()
    })

    fireEvent.change(screen.getByLabelText('分类'), { target: { value: '' } })
    fireEvent.click(screen.getByRole('button', { name: '保存' }))

    await waitFor(() => {
      expect(mockUpdateAiReplyStyle).toHaveBeenCalledWith('style-1', {
        styleName: '温暖风格',
        stylePrompt: 'style prompt',
        category: undefined,
        description: 'style desc',
      })
    })
  })
})
