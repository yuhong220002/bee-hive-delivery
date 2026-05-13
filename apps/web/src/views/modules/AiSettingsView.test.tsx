import type { ReactNode } from 'react'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import AiSettingsView from './AiSettingsView'
import { AiProductImportRequestError } from '@/lib/aiProductService'

const {
  listAiProductsMock,
  listIndustryKnowledgeMock,
  createIndustryKnowledgeMock,
  updateIndustryKnowledgeMock,
  deleteIndustryKnowledgeMock,
  importAiProductsMock,
  generateAiProductImagePresignMock,
  uploadAiProductImageToCosMock,
  listAiReplyStylesMock,
  getAiPersonasMock,
} = vi.hoisted(() => ({
  listAiProductsMock: vi.fn(),
  listIndustryKnowledgeMock: vi.fn(),
  createIndustryKnowledgeMock: vi.fn(),
  updateIndustryKnowledgeMock: vi.fn(),
  deleteIndustryKnowledgeMock: vi.fn(),
  importAiProductsMock: vi.fn(),
  generateAiProductImagePresignMock: vi.fn(),
  uploadAiProductImageToCosMock: vi.fn(),
  listAiReplyStylesMock: vi.fn(),
  getAiPersonasMock: vi.fn(),
}))

const originalCreateObjectURL = URL.createObjectURL
const originalRevokeObjectURL = URL.revokeObjectURL

vi.mock('@/components/widgets/WecomAccountList', () => ({
  default: () => <div>WecomAccountList</div>,
}))

vi.mock('@/components/widgets/WecomBindDialog', () => ({
  default: () => null,
}))

vi.mock('@/components/widgets/Dialog', () => ({
  default: ({ open, title, children, footer, onClose }: { open: boolean; title: string; children: ReactNode; footer: ReactNode; onClose: () => void }) => {
    if (!open) {
      return null
    }
    return (
      <div>
        <h2>{title}</h2>
        <button type="button" onClick={onClose}>关闭弹窗</button>
        <div>{children}</div>
        <div>{footer}</div>
      </div>
    )
  },
}))

vi.mock('@/components/widgets/DataTable', () => ({
  default: ({
    data,
    onAdd,
    onImport,
    onEdit,
    onDelete,
    emptyText,
  }: {
    data?: Array<Record<string, string>>
    onAdd?: () => void
    onImport?: (file: File) => void | Promise<void>
    onEdit?: (index: number) => void
    onDelete?: (index: number) => void | Promise<void>
    emptyText?: string
  }) => (
    <div>
      {onAdd ? <button type="button" onClick={onAdd}>新建</button> : null}
      {onImport ? (
        <input
          type="file"
          data-testid="table-import-input"
          onChange={(event) => {
            const file = (event.target as HTMLInputElement).files?.[0]
            if (file) {
              void onImport(file)
            }
          }}
        />
      ) : null}
      {data?.map((row, index) => (
        <div key={`${row.question ?? 'row'}-${index}`}>
          {'question' in row ? <span>{row.question}</span> : null}
          {'answer' in row ? <span>{row.answer}</span> : null}
          {onEdit ? <button type="button" onClick={() => onEdit(index)}>编辑{index}</button> : null}
          {onDelete ? <button type="button" onClick={() => { void onDelete(index) }}>删除{index}</button> : null}
        </div>
      ))}
      {emptyText ? <span>{emptyText}</span> : null}
    </div>
  ),
}))

vi.mock('@/components/widgets/ReplyStyleSelector', () => ({
  default: ({ options, value, loading, disabled, errorMessage }: { options: Array<{ styleCode: string; styleName: string }>; value: string | null; loading?: boolean; disabled?: boolean; errorMessage?: string | null }) => (
    <div data-testid="reply-style-selector">
      {loading && <span>回复风格加载中</span>}
      {errorMessage && <span>{errorMessage}</span>}
      {!loading && !errorMessage && options.length === 0 && <span>暂无可用的回复风格</span>}
      {options.map((opt) => (
        <button key={opt.styleCode} type="button" disabled={disabled} data-style-code={opt.styleCode} className={value === opt.styleCode ? 'active' : ''}>
          {opt.styleName}
        </button>
      ))}
    </div>
  ),
}))

vi.mock('@/lib/api', () => ({
  resolveUrl: (path: string) => path,
}))

vi.mock('@/lib/aiPersonaService', () => ({
  getAiPersonas: getAiPersonasMock,
}))

vi.mock('@/lib/industryKnowledgeService', () => ({
  listIndustryKnowledge: listIndustryKnowledgeMock,
  createIndustryKnowledge: createIndustryKnowledgeMock,
  updateIndustryKnowledge: updateIndustryKnowledgeMock,
  deleteIndustryKnowledge: deleteIndustryKnowledgeMock,
}))

vi.mock('@/lib/aiProductService', async () => {
  const actual = await vi.importActual<typeof import('@/lib/aiProductService')>('@/lib/aiProductService')
  return {
    ...actual,
    listAiProducts: listAiProductsMock,
    importAiProducts: importAiProductsMock,
    generateAiProductImagePresign: generateAiProductImagePresignMock,
    uploadAiProductImageToCos: uploadAiProductImageToCosMock,
  }
})

vi.mock('@/lib/aiReplyStyleService', () => ({
  listAiReplyStyles: listAiReplyStylesMock,
}))

describe('AiSettingsView', () => {
  afterEach(() => {
    cleanup()
  })

  beforeEach(() => {
    URL.createObjectURL = vi.fn(() => 'blob:preview')
    URL.revokeObjectURL = vi.fn()
    listAiProductsMock.mockReset()
    listIndustryKnowledgeMock.mockReset()
    createIndustryKnowledgeMock.mockReset()
    updateIndustryKnowledgeMock.mockReset()
    deleteIndustryKnowledgeMock.mockReset()
    importAiProductsMock.mockReset()
    generateAiProductImagePresignMock.mockReset()
    uploadAiProductImageToCosMock.mockReset()
    listAiReplyStylesMock.mockReset()
    getAiPersonasMock.mockReset()

    listAiProductsMock.mockResolvedValue([])
    listIndustryKnowledgeMock.mockResolvedValue([])
    listAiReplyStylesMock.mockResolvedValue([])
    getAiPersonasMock.mockResolvedValue([])
    createIndustryKnowledgeMock.mockResolvedValue({
      id: 'knowledge-1',
      question: '默认问题',
      answer: '默认回答',
      createdTime: '2026-04-19 10:00:00',
      updatedTime: '2026-04-19 10:00:00',
    })
    updateIndustryKnowledgeMock.mockResolvedValue({
      id: 'knowledge-1',
      question: '默认问题',
      answer: '默认回答',
      createdTime: '2026-04-19 10:00:00',
      updatedTime: '2026-04-19 10:00:00',
    })
    deleteIndustryKnowledgeMock.mockResolvedValue(undefined)
    uploadAiProductImageToCosMock.mockResolvedValue(undefined)
    importAiProductsMock.mockRejectedValue(new AiProductImportRequestError(
      '导入文件校验失败',
      {
        items: [],
        summary: {
          totalRows: 2,
          successRows: 0,
          failedRows: 2,
        },
        errors: [
          { rowNumber: 3, field: '商品名称', message: '商品名称不能为空' },
          { rowNumber: 4, field: '商品链接', message: '商品链接格式不合法' },
        ],
      },
    ))
  })

  afterEach(() => {
    URL.createObjectURL = originalCreateObjectURL
    URL.revokeObjectURL = originalRevokeObjectURL
  })

  it('should render multiline import errors for products', async () => {
    render(<AiSettingsView />)

    fireEvent.click(screen.getByRole('button', { name: '商品管理' }))

    const input = screen.getByTestId('table-import-input') as HTMLInputElement
    const file = new File(['x'], 'products.csv', { type: 'text/csv' })
    fireEvent.change(input, { target: { files: [file] } })

    await waitFor(() => {
      expect(screen.getByText(/共 2 行，失败 2 行/)).toBeTruthy()
    })

    expect(screen.getByText(/第3行 商品名称：商品名称不能为空/)).toBeTruthy()
    expect(screen.getByText(/第4行 商品链接：商品链接格式不合法/)).toBeTruthy()
  })

  it('should prevent closing product dialog while image upload is in progress', async () => {
    generateAiProductImagePresignMock.mockReturnValue(new Promise(() => {}))

    render(<AiSettingsView />)

    fireEvent.click(screen.getByRole('button', { name: '商品管理' }))
    fireEvent.click(screen.getByRole('button', { name: '新建' }))

    const imageInput = document.querySelector('input[accept="image/*"]') as HTMLInputElement
    expect(imageInput).not.toBeNull()

    const file = new File(['image'], 'product.jpg', { type: 'image/jpeg' })
    fireEvent.change(imageInput, { target: { files: [file] } })

    await waitFor(() => {
      expect(screen.getByRole('button', { name: '取消' }).hasAttribute('disabled')).toBe(true)
      expect(screen.queryAllByText((_, element) => element?.textContent?.includes('上传中') ?? false).length).toBeGreaterThan(0)
    })

    fireEvent.click(screen.getByRole('button', { name: '关闭弹窗' }))
    expect(screen.getByText('新建商品')).toBeTruthy()
  })

  it('should render knowledge items from backend', async () => {
    listIndustryKnowledgeMock.mockResolvedValue([{ id: 'knowledge-1', question: '问题一', answer: '回答一', createdTime: '', updatedTime: '' }])

    render(<AiSettingsView />)
    fireEvent.click(screen.getByRole('button', { name: '行业知识' }))

    await waitFor(() => {
      expect(screen.getByText('问题一')).toBeTruthy()
      expect(screen.getByText('回答一')).toBeTruthy()
    })
  })

  it('should create knowledge via backend service', async () => {
    listIndustryKnowledgeMock
      .mockResolvedValueOnce([])
      .mockResolvedValueOnce([{ id: 'knowledge-1', question: '新问题', answer: '新回答', createdTime: '', updatedTime: '' }])

    render(<AiSettingsView />)
    fireEvent.click(screen.getByRole('button', { name: '行业知识' }))
    fireEvent.click(screen.getByRole('button', { name: '新增' }))
    fireEvent.change(screen.getByPlaceholderText('如：这款精华适合什么肤质？/ 孕期可以用吗？/ 有正品保障吗？'), { target: { value: '新问题' } })
    fireEvent.change(screen.getByPlaceholderText('如：本产品适合干性至混合性肌肤，含有透明质酸成分，深层保湿。如有过敏不适请立即停用并咨询医生。'), { target: { value: '新回答' } })
    fireEvent.click(screen.getAllByRole('button', { name: '保存' })[1])

    await waitFor(() => {
      expect(createIndustryKnowledgeMock).toHaveBeenCalledWith({ question: '新问题', answer: '新回答' })
      expect(screen.getByText('新问题')).toBeTruthy()
    })
  })

  it('should update knowledge via backend service', async () => {
    listIndustryKnowledgeMock
      .mockResolvedValueOnce([{ id: 'knowledge-1', question: '旧问题', answer: '旧回答', createdTime: '', updatedTime: '' }])
      .mockResolvedValueOnce([{ id: 'knowledge-1', question: '新问题', answer: '新回答', createdTime: '', updatedTime: '' }])

    render(<AiSettingsView />)
    fireEvent.click(screen.getByRole('button', { name: '行业知识' }))

    await waitFor(() => {
      expect(screen.getByText('旧问题')).toBeTruthy()
    })

    fireEvent.click(screen.getByRole('button', { name: '编辑0' }))
    fireEvent.change(screen.getByPlaceholderText('如：这款精华适合什么肤质？/ 孕期可以用吗？/ 有正品保障吗？'), { target: { value: '新问题' } })
    fireEvent.change(screen.getByPlaceholderText('如：本产品适合干性至混合性肌肤，含有透明质酸成分，深层保湿。如有过敏不适请立即停用并咨询医生。'), { target: { value: '新回答' } })
    fireEvent.click(screen.getAllByRole('button', { name: '保存' })[1])

    await waitFor(() => {
      expect(updateIndustryKnowledgeMock).toHaveBeenCalledWith('knowledge-1', { question: '新问题', answer: '新回答' })
      expect(screen.getByText('新问题')).toBeTruthy()
    })
  })

  it('should delete knowledge via backend service', async () => {
    listIndustryKnowledgeMock
      .mockResolvedValueOnce([{ id: 'knowledge-1', question: '待删除问题', answer: '待删除回答', createdTime: '', updatedTime: '' }])
      .mockResolvedValueOnce([])

    render(<AiSettingsView />)
    fireEvent.click(screen.getByRole('button', { name: '行业知识' }))

    await waitFor(() => {
      expect(screen.getByText('待删除问题')).toBeTruthy()
    })

    fireEvent.click(screen.getByRole('button', { name: '删除0' }))

    await waitFor(() => {
      expect(deleteIndustryKnowledgeMock).toHaveBeenCalledWith('knowledge-1')
    })
  })

  it('should show knowledge load error from backend', async () => {
    listIndustryKnowledgeMock.mockRejectedValue(new Error('行业知识加载失败'))

    render(<AiSettingsView />)
    fireEvent.click(screen.getByRole('button', { name: '行业知识' }))

    await waitFor(() => {
      expect(screen.getByText('行业知识加载失败')).toBeTruthy()
    })
  })

  it('should render enabled reply styles and filter out disabled ones', async () => {
    listAiReplyStylesMock.mockResolvedValue([
      { id: '1', tenantId: 'system', styleCode: 'warm', styleName: '温暖', stylePrompt: '温暖回答', status: 'ENABLED', description: '温暖风格', createdTime: null, updatedTime: null },
      { id: '2', tenantId: 'system', styleCode: 'legacy', styleName: '旧风格', stylePrompt: '旧回答', status: 'DISABLED', description: '已停用', createdTime: null, updatedTime: null },
    ])

    render(<AiSettingsView />)

    await waitFor(() => {
      expect(screen.getByText('温暖')).toBeTruthy()
    })

    expect(listAiReplyStylesMock).toHaveBeenCalledWith('SYS_PRESET')
    expect(screen.queryByText('旧风格')).toBeNull()
    expect(screen.getByTestId('reply-style-selector').querySelector('.active')?.textContent).toBe('温暖')
  })

  it('should disable reply style selector when no enabled styles', async () => {
    listAiReplyStylesMock.mockResolvedValue([
      { id: '1', tenantId: 'system', styleCode: 'legacy', styleName: '旧风格', stylePrompt: '旧回答', status: 'DISABLED', description: '已停用', createdTime: null, updatedTime: null },
    ])

    render(<AiSettingsView />)

    await waitFor(() => {
      expect(screen.getByText('暂无可用的回复风格')).toBeTruthy()
    })
  })

  it('should show reply style error and disable selector on fetch failure', async () => {
    listAiReplyStylesMock.mockRejectedValue(new Error('reply styles unavailable'))

    render(<AiSettingsView />)

    await waitFor(() => {
      expect(screen.getByText('reply styles unavailable')).toBeTruthy()
    })

    const buttons = screen.getByTestId('reply-style-selector').querySelectorAll('button')
    expect(buttons.length).toBe(0)
  })

  it('should fallback to first enabled style when current value is missing', async () => {
    listAiReplyStylesMock.mockResolvedValue([
      { id: '1', tenantId: 'system', styleCode: 'warm', styleName: '温暖', stylePrompt: '温暖回答', status: 'ENABLED', description: '温暖风格', createdTime: null, updatedTime: null },
    ])

    render(<AiSettingsView />)

    await waitFor(() => {
      expect(screen.getByTestId('reply-style-selector').querySelector('.active')?.textContent).toBe('温暖')
    })
  })

  // --- Persona tests ---

  it('should render persona options from backend and remove legacy mock labels', async () => {
    getAiPersonasMock.mockResolvedValue([
      { id: 'p1', tenantId: 't1', personaCode: 'xiaoyi', personaName: '大C', systemPrompt: null, temperature: null, maxTokens: null, maxHistoryMessages: null, status: 'ENABLED', description: '自信专业', createdTime: null, updatedTime: null },
      { id: 'p2', tenantId: 't1', personaCode: 'xiaoq', personaName: '小Q', systemPrompt: null, temperature: null, maxTokens: null, maxHistoryMessages: null, status: 'ENABLED', description: '亲和友善', createdTime: null, updatedTime: null },
    ])

    render(<AiSettingsView />)

    await waitFor(() => {
      expect(screen.getByText('大C')).toBeTruthy()
      expect(screen.getByText('小Q')).toBeTruthy()
    })

    expect(getAiPersonasMock).toHaveBeenCalledWith('SYS_PRESET')
    expect(screen.getByText('自信专业')).toBeTruthy()
    expect(screen.getByText('亲和友善')).toBeTruthy()
  })

  it('should default to first enabled persona and fallback to custom', async () => {
    getAiPersonasMock.mockResolvedValue([
      { id: 'p1', tenantId: 't1', personaCode: 'xiaoyi', personaName: '大C', systemPrompt: null, temperature: null, maxTokens: null, maxHistoryMessages: null, status: 'ENABLED', description: null, createdTime: null, updatedTime: null },
    ])

    render(<AiSettingsView />)

    await waitFor(() => {
      expect(screen.getByText('大C').closest('button')?.className).toContain('border-primary')
    })
  })

  it('should switch active persona selection from backend data', async () => {
    getAiPersonasMock.mockResolvedValue([
      { id: 'p1', tenantId: 't1', personaCode: 'xiaoyi', personaName: '大C', systemPrompt: null, temperature: null, maxTokens: null, maxHistoryMessages: null, status: 'ENABLED', description: null, createdTime: null, updatedTime: null },
      { id: 'p2', tenantId: 't1', personaCode: 'xiaoq', personaName: '小Q', systemPrompt: null, temperature: null, maxTokens: null, maxHistoryMessages: null, status: 'ENABLED', description: null, createdTime: null, updatedTime: null },
    ])

    render(<AiSettingsView />)

    await waitFor(() => {
      expect(screen.getByText('大C')).toBeTruthy()
    })

    fireEvent.click(screen.getByText('小Q'))

    expect(screen.getByText('小Q').closest('button')?.className).toContain('bg-brand-soft')
    expect(screen.getByText('大C').closest('button')?.className).toContain('bg-white')

    // Reply style area still renders
    expect(screen.getByTestId('reply-style-selector')).toBeTruthy()
  })

  it('should keep custom option available when persona list is empty', async () => {
    getAiPersonasMock.mockResolvedValue([])

    render(<AiSettingsView />)

    await waitFor(() => {
      expect(screen.getByText('自定义')).toBeTruthy()
    })

    expect(screen.getByText('暂无可用的 AI 客服形象')).toBeTruthy()
    expect(screen.getByText('自定义').closest('button')?.className).toContain('border-primary')
  })

  it('should keep custom option available when persona service returns undefined', async () => {
    getAiPersonasMock.mockResolvedValue(undefined)

    render(<AiSettingsView />)

    await waitFor(() => {
      expect(screen.getByText('自定义')).toBeTruthy()
    })

    expect(screen.getByText('暂无可用的 AI 客服形象')).toBeTruthy()
    expect(screen.queryByText("Cannot read properties of undefined (reading 'filter')")).toBeNull()
  })

  it('should keep ai settings view usable when persona fetch fails', async () => {
    getAiPersonasMock.mockRejectedValue(new Error('AI客服形象加载失败'))

    render(<AiSettingsView />)

    await waitFor(() => {
      expect(screen.getByText('AI客服形象加载失败')).toBeTruthy()
    })

    expect(screen.getByText('自定义')).toBeTruthy()
    expect(screen.getByText('总览')).toBeTruthy()
  })

  it('should show persona error message while preserving custom workflow', async () => {
    getAiPersonasMock.mockRejectedValue(new Error('AI客服形象加载失败'))

    render(<AiSettingsView />)

    await waitFor(() => {
      expect(screen.getByText('AI客服形象加载失败')).toBeTruthy()
    })

    const customBtn = screen.getByText('自定义').closest('button')!
    expect(customBtn.className).toContain('border-primary')

    fireEvent.click(customBtn)
    expect(screen.getByPlaceholderText('名称')).toBeTruthy()
  })

  it('should filter disabled personas from backend results', async () => {
    getAiPersonasMock.mockResolvedValue([
      { id: 'p1', tenantId: 't1', personaCode: 'xiaoyi', personaName: '大C', systemPrompt: null, temperature: null, maxTokens: null, maxHistoryMessages: null, status: 'ENABLED', description: '启用态', createdTime: null, updatedTime: null },
      { id: 'p2', tenantId: 't1', personaCode: 'disabled', personaName: '已禁用', systemPrompt: null, temperature: null, maxTokens: null, maxHistoryMessages: null, status: 'DISABLED', description: '禁用态', createdTime: null, updatedTime: null },
    ])

    render(<AiSettingsView />)

    await waitFor(() => {
      expect(screen.getByText('大C')).toBeTruthy()
    })

    expect(screen.queryByText('已禁用')).toBeNull()
    expect(screen.queryByText('禁用态')).toBeNull()
  })
})
