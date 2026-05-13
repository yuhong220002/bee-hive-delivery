import { cleanup, fireEvent, render, screen, waitFor, within } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import InternalJuziAgentBindingView from './InternalJuziAgentBindingView'

const {
  mockListJuziAgentBindings,
  mockUpdateJuziAgentBinding,
  mockListAiProviders,
  mockListAiModels,
} = vi.hoisted(() => ({
  mockListJuziAgentBindings: vi.fn(),
  mockUpdateJuziAgentBinding: vi.fn(),
  mockListAiProviders: vi.fn(),
  mockListAiModels: vi.fn(),
}))

vi.mock('@/lib/juziAgentBindingService', async () => {
  const actual = await vi.importActual<typeof import('@/lib/juziAgentBindingService')>('@/lib/juziAgentBindingService')
  return {
    ...actual,
    listJuziAgentBindings: mockListJuziAgentBindings,
    updateJuziAgentBinding: mockUpdateJuziAgentBinding,
    listAiProviders: mockListAiProviders,
    listAiModels: mockListAiModels,
  }
})

const providers = [
  { id: 'p1', providerCode: 'openai', status: 'ENABLED' },
  { id: 'p2', providerCode: 'deepseek', status: 'ENABLED' },
]

const models = [
  { id: 'm1', providerCode: 'openai', modelCode: 'gpt-4o' },
  { id: 'm2', providerCode: 'openai', modelCode: 'gpt-4o-mini' },
  { id: 'm3', providerCode: 'deepseek', modelCode: 'deepseek-chat' },
]

const bindings = [
  {
    id: 'b1',
    tenantId: 'system',
    bindingId: 'tb-1',
    agentId: 'agent-1',
    agentName: '客服小助手',
    botNickName: '小翊客服',
    providerCode: 'openai',
    modelCode: 'gpt-4o',
    status: 'ENABLED',
    description: 'test binding',
    createdTime: '2026-04-24T10:00:00Z',
    updatedTime: '2026-04-24T11:00:00Z',
  },
]

function setDefaultSuccessData(options?: {
  bindingsData?: typeof bindings
  providersData?: typeof providers
  modelsData?: typeof models
}) {
  mockListJuziAgentBindings.mockResolvedValue(options?.bindingsData ?? bindings)
  mockListAiProviders.mockResolvedValue(options?.providersData ?? providers)
  mockListAiModels.mockResolvedValue(options?.modelsData ?? models)
}

async function renderAndWaitForLoadedView() {
  render(<InternalJuziAgentBindingView />)

  expect(screen.getByText('正在加载数据...')).toBeTruthy()

  await waitFor(() => {
    expect(screen.getByText('小翊客服')).toBeTruthy()
  })
}

function getBindingControls() {
  const [providerSelect, modelSelect] = screen.getAllByRole('combobox') as HTMLSelectElement[]
  const saveButton = screen.getByRole('button', { name: '保存' }) as HTMLButtonElement
  return { providerSelect, modelSelect, saveButton }
}

describe('InternalJuziAgentBindingView', () => {
  beforeEach(() => {
    mockListJuziAgentBindings.mockReset()
    mockUpdateJuziAgentBinding.mockReset()
    mockListAiProviders.mockReset()
    mockListAiModels.mockReset()
    setDefaultSuccessData()
  })

  afterEach(() => {
    cleanup()
  })

  it('shows loading state on mount while data loads', () => {
    mockListJuziAgentBindings.mockReturnValue(new Promise(() => {}))
    mockListAiProviders.mockReturnValue(new Promise(() => {}))
    mockListAiModels.mockReturnValue(new Promise(() => {}))

    render(<InternalJuziAgentBindingView />)

    expect(screen.getByText('正在加载数据...')).toBeTruthy()
  })

  it('shows empty state when binding list is empty', async () => {
    mockListJuziAgentBindings.mockResolvedValue([])

    render(<InternalJuziAgentBindingView />)

    await waitFor(() => {
      expect(screen.getByText('暂无绑定的账号')).toBeTruthy()
    })
  })

  it('loads data and renders binding row fields and selects', async () => {
    await renderAndWaitForLoadedView()

    expect(screen.getByText('机器人:')).toBeTruthy()
    expect(screen.getByText('小翊客服')).toBeTruthy()
    expect(screen.getByText('AI 代理:')).toBeTruthy()
    expect(screen.getByText('客服小助手')).toBeTruthy()
    expect(screen.getByText('ENABLED')).toBeTruthy()

    const { providerSelect, modelSelect } = getBindingControls()

    expect(providerSelect.value).toBe('openai')
    expect(modelSelect.value).toBe('gpt-4o')

    const providerOptions = within(providerSelect).getAllByRole('option')
    expect(providerOptions.map((option) => (option as HTMLOptionElement).value)).toEqual(['', 'openai', 'deepseek'])

    const modelOptions = within(modelSelect).getAllByRole('option')
    expect(modelOptions.map((option) => (option as HTMLOptionElement).value)).toEqual(['', 'gpt-4o', 'gpt-4o-mini'])
  })

  it('filters model options when provider changes and clears stale model selection', async () => {
    await renderAndWaitForLoadedView()

    const { providerSelect, modelSelect } = getBindingControls()

    fireEvent.change(providerSelect, { target: { value: 'deepseek' } })

    await waitFor(() => {
      expect(providerSelect.value).toBe('deepseek')
      expect(modelSelect.value).toBe('')
    })

    const modelOptions = within(modelSelect).getAllByRole('option')
    expect(modelOptions.map((option) => (option as HTMLOptionElement).value)).toEqual(['', 'deepseek-chat'])
  })

  it('saves successfully with correct payload and no tenantId', async () => {
    const updatedBinding = {
      ...bindings[0],
      providerCode: 'deepseek',
      modelCode: 'deepseek-chat',
    }
    mockUpdateJuziAgentBinding.mockResolvedValue(updatedBinding)

    await renderAndWaitForLoadedView()

    const { providerSelect, modelSelect, saveButton } = getBindingControls()

    fireEvent.change(providerSelect, { target: { value: 'deepseek' } })
    fireEvent.change(modelSelect, { target: { value: 'deepseek-chat' } })
    fireEvent.click(saveButton)

    await waitFor(() => {
      expect(mockUpdateJuziAgentBinding).toHaveBeenCalledTimes(1)
      expect(mockUpdateJuziAgentBinding).toHaveBeenCalledWith('tb-1', {
        agentId: 'agent-1',
        providerCode: 'deepseek',
        modelCode: 'deepseek-chat',
        description: 'test binding',
      })
      expect(screen.getByRole('alert').textContent).toContain('保存成功')
    })

    expect(mockUpdateJuziAgentBinding.mock.calls[0][1]).not.toHaveProperty('tenantId')
  })

  it('preserves draft selections when save fails', async () => {
    mockUpdateJuziAgentBinding.mockRejectedValue(new Error('保存失败，请稍后重试'))

    await renderAndWaitForLoadedView()

    const { providerSelect, modelSelect, saveButton } = getBindingControls()

    fireEvent.change(providerSelect, { target: { value: 'deepseek' } })
    fireEvent.change(modelSelect, { target: { value: 'deepseek-chat' } })
    fireEvent.click(saveButton)

    await waitFor(() => {
      expect(screen.getByRole('alert').textContent).toContain('保存失败，请稍后重试')
    })

    expect(providerSelect.value).toBe('deepseek')
    expect(modelSelect.value).toBe('deepseek-chat')
  })

  it('disables save during request and only updates once on double click', async () => {
    let resolveUpdate: ((value: typeof bindings[0]) => void) | undefined
    mockUpdateJuziAgentBinding.mockImplementation(
      () => new Promise<typeof bindings[0]>((resolve) => {
        resolveUpdate = resolve
      }),
    )

    await renderAndWaitForLoadedView()

    const { providerSelect, modelSelect, saveButton } = getBindingControls()

    fireEvent.change(providerSelect, { target: { value: 'deepseek' } })
    fireEvent.change(modelSelect, { target: { value: 'deepseek-chat' } })
    fireEvent.click(saveButton)

    await waitFor(() => {
      expect(saveButton.disabled).toBe(true)
    })

    fireEvent.click(saveButton)

    expect(mockUpdateJuziAgentBinding).toHaveBeenCalledTimes(1)

    ;(resolveUpdate as (value: typeof bindings[0]) => void)({
      ...bindings[0],
      providerCode: 'deepseek',
      modelCode: 'deepseek-chat',
    })

    await waitFor(() => {
      expect(screen.getByRole('alert').textContent).toContain('保存成功')
    })
  })

  it('shows stale warning and disables save when provider is missing', async () => {
    mockListAiProviders.mockResolvedValue([{ id: 'p2', providerCode: 'deepseek', status: 'ENABLED' }])

    await renderAndWaitForLoadedView()

    const { providerSelect, modelSelect, saveButton } = getBindingControls()

    expect(providerSelect.value).toBe('openai')
    expect(modelSelect.value).toBe('gpt-4o')
    expect(screen.getByText('当前供应商不可用，请重新选择')).toBeTruthy()
    expect(saveButton.disabled).toBe(true)
  })

  it('shows top card error when initial load fails', async () => {
    mockListJuziAgentBindings.mockRejectedValue(new Error('获取绑定列表失败'))

    render(<InternalJuziAgentBindingView />)

    await waitFor(() => {
      expect(screen.getByRole('alert').textContent).toContain('获取绑定列表失败')
    })
  })
})
