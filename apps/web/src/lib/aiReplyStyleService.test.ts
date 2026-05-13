import { afterEach, describe, expect, it, vi } from 'vitest'
import {
  createAiReplyStyle,
  getAiReplyStyleById,
  listAiReplyStyles,
  updateAiReplyStyle,
  updateAiReplyStyleStatus,
} from './aiReplyStyleService'

const requestJsonMock = vi.hoisted(() => vi.fn())

vi.mock('./api', () => ({
  requestJson: requestJsonMock,
}))

describe('aiReplyStyleService', () => {
  afterEach(() => {
    vi.restoreAllMocks()
    requestJsonMock.mockReset()
  })

  const replyStyle = {
    id: 'style-1',
    tenantId: 'system',
    category: 'SYS_PRESET',
    styleCode: 'warm',
    styleName: '温暖',
    stylePrompt: '请温暖回复',
    status: 'ENABLED',
    description: '温暖风格',
    createdTime: '2026-04-20T10:00:00',
    updatedTime: '2026-04-20T10:00:00',
  } as const

  it('should fetch reply styles from correct endpoint', async () => {
    requestJsonMock.mockResolvedValue([
      replyStyle,
      { id: 'style-2', tenantId: 'system', category: 'SYS_PRESET', styleCode: 'legacy', styleName: '旧风格', stylePrompt: '旧回答', status: 'DISABLED', description: '已停用', createdTime: '2026-04-20T10:00:00', updatedTime: '2026-04-20T10:00:00' },
    ])

    const result = await listAiReplyStyles()

    expect(requestJsonMock).toHaveBeenCalledWith('/api/v1/ai/reply-styles')
    expect(result).toHaveLength(2)
    expect(result[0].styleCode).toBe('warm')
    expect(result[1].status).toBe('DISABLED')
  })

  it('should append category query when category is provided', async () => {
    requestJsonMock.mockResolvedValue([])
    await listAiReplyStyles('SYS_PRESET')
    expect(requestJsonMock).toHaveBeenCalledWith('/api/v1/ai/reply-styles?category=SYS_PRESET')
  })

  it('should keep endpoint without query when category is omitted', async () => {
    requestJsonMock.mockResolvedValue([])
    await listAiReplyStyles()
    expect(requestJsonMock).toHaveBeenCalledWith('/api/v1/ai/reply-styles')
  })

  it('should treat null reply styles data as empty array', async () => {
    requestJsonMock.mockResolvedValue(null)
    await expect(listAiReplyStyles()).resolves.toEqual([])
  })

  it('should propagate requestJson errors', async () => {
    requestJsonMock.mockRejectedValue(new Error('reply styles unavailable'))
    await expect(listAiReplyStyles()).rejects.toThrow('reply styles unavailable')
  })

  describe('mutations and detail queries', () => {
    it('should create reply style with correct payload', async () => {
      requestJsonMock.mockResolvedValue(replyStyle)

      const payload = {
        styleCode: 'warm',
        styleName: '温暖',
        stylePrompt: '请温暖回复',
        category: 'SYS_PRESET',
        description: '温暖风格',
      } as const

      await expect(createAiReplyStyle(payload)).resolves.toEqual(replyStyle)
      expect(requestJsonMock).toHaveBeenCalledWith('/api/v1/ai/reply-styles', {
        method: 'POST',
        body: JSON.stringify(payload),
      })
    })

    it('should omit category when reply style is uncategorized', async () => {
      requestJsonMock.mockResolvedValue({ ...replyStyle, category: null })

      const payload = {
        styleCode: 'warm',
        styleName: '温暖',
        stylePrompt: '请温暖回复',
        description: '温暖风格',
      }

      await createAiReplyStyle(payload)
      expect(requestJsonMock).toHaveBeenCalledWith('/api/v1/ai/reply-styles', {
        method: 'POST',
        body: JSON.stringify(payload),
      })
    })

    it('should fetch reply style by id', async () => {
      requestJsonMock.mockResolvedValue(replyStyle)

      await expect(getAiReplyStyleById('style-1')).resolves.toEqual(replyStyle)
      expect(requestJsonMock).toHaveBeenCalledWith('/api/v1/ai/reply-styles/style-1')
    })

    it('should update reply style with correct payload', async () => {
      requestJsonMock.mockResolvedValue({ ...replyStyle, styleName: '更温暖' })

      const payload = {
        styleName: '更温暖',
        stylePrompt: '请更加温暖回复',
        category: 'SYS_PRESET',
        description: '已更新',
      } as const

      await updateAiReplyStyle('style-1', payload)
      expect(requestJsonMock).toHaveBeenCalledWith('/api/v1/ai/reply-styles/style-1', {
        method: 'PUT',
        body: JSON.stringify(payload),
      })
    })

    it('should omit category when updating reply style to uncategorized payload', async () => {
      requestJsonMock.mockResolvedValue({ ...replyStyle, category: null })

      const payload = {
        styleName: '更温暖',
        stylePrompt: '请更加温暖回复',
        description: '已更新',
      }

      await updateAiReplyStyle('style-1', payload)
      expect(requestJsonMock).toHaveBeenCalledWith('/api/v1/ai/reply-styles/style-1', {
        method: 'PUT',
        body: JSON.stringify(payload),
      })
    })

    it('should update reply style status with patch request', async () => {
      requestJsonMock.mockResolvedValue({ ...replyStyle, status: 'DISABLED' })

      await updateAiReplyStyleStatus('style-1', 'DISABLED')
      expect(requestJsonMock).toHaveBeenCalledWith('/api/v1/ai/reply-styles/style-1/status', {
        method: 'PATCH',
        body: JSON.stringify({ status: 'DISABLED' }),
      })
    })

    it('should propagate requestJson errors for new functions', async () => {
      requestJsonMock.mockRejectedValue(new Error('reply style request failed'))

      await expect(createAiReplyStyle({
        styleCode: 'warm',
        styleName: '温暖',
        stylePrompt: '请温暖回复',
        category: 'SYS_PRESET',
      })).rejects.toThrow('reply style request failed')
      await expect(getAiReplyStyleById('style-1')).rejects.toThrow('reply style request failed')
      await expect(updateAiReplyStyle('style-1', { styleName: '更温暖' })).rejects.toThrow('reply style request failed')
      await expect(updateAiReplyStyleStatus('style-1', 'DISABLED')).rejects.toThrow('reply style request failed')
    })
  })
})
