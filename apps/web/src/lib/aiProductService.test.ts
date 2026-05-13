import { afterEach, describe, expect, it, vi } from 'vitest'
import {
  AiProductImportRequestError,
  createAiProduct,
  formatAiProductImportError,
  importAiProducts,
  listAiProducts,
} from './aiProductService'

const requestJsonMock = vi.hoisted(() => vi.fn())
const fetchWithAuthMock = vi.hoisted(() => vi.fn())

vi.mock('./api', () => ({
  requestJson: requestJsonMock,
  fetchWithAuth: fetchWithAuthMock,
}))

describe('aiProductService', () => {
  afterEach(() => {
    vi.restoreAllMocks()
    requestJsonMock.mockReset()
    fetchWithAuthMock.mockReset()
  })

  it('should treat missing product list data as empty array', async () => {
    requestJsonMock.mockResolvedValue(null)
    await expect(listAiProducts()).resolves.toEqual([])
  })

  it('should send create request with correct payload', async () => {
    requestJsonMock.mockResolvedValue({
      id: 'p1', photoAssetId: null, photo: null, name: '精华液', description: '补水保湿', pricing: '¥199', priceRedline: '¥199', creator: 'admin', updatedAt: '2026-04-20T10:00:00', link: 'https://example.com/p/1', triggerKeywords: [], status: 'ACTIVE', source: 'MANUAL',
    })

    await createAiProduct({
      name: '精华液',
      description: '补水保湿',
      pricingAmount: 199,
      priceRedlineAmount: 199,
      productLink: 'https://example.com/p/1',
      triggerKeywords: [],
    })

    expect(requestJsonMock).toHaveBeenCalledWith('/api/admin/v1/ai-products', {
      method: 'POST',
      body: JSON.stringify({
        name: '精华液',
        description: '补水保湿',
        imageObjectKey: null,
        imageOriginalFilename: null,
        pricingAmount: 199,
        priceRedlineAmount: 199,
        productLink: 'https://example.com/p/1',
        triggerKeywords: [],
      }),
    })
  })

  it('should propagate requestJson errors', async () => {
    requestJsonMock.mockRejectedValue(new Error('价格红线不能高于定价'))
    await expect(createAiProduct({
      name: '精华液',
      description: '补水保湿',
      pricingAmount: 199,
      priceRedlineAmount: 299,
      productLink: 'https://example.com/p/1',
      triggerKeywords: [],
    })).rejects.toThrow('价格红线不能高于定价')
  })

  it('should keep structured import errors from backend', async () => {
    fetchWithAuthMock.mockResolvedValue({
      ok: false,
      status: 400,
      headers: { get: () => 'application/json' },
      json: async () => ({
        code: 400,
        message: '导入文件校验失败',
        data: {
          items: [],
          summary: { totalRows: 2, successRows: 0, failedRows: 2 },
          errors: [{ rowNumber: 3, field: '商品名称/商品链接', message: '商品名称和链接组合已存在' }],
        },
      }),
    })

    const file = new File(['content'], 'products.csv', { type: 'text/csv' })
    await expect(importAiProducts(file)).rejects.toBeInstanceOf(AiProductImportRequestError)

    try {
      await importAiProducts(file)
    } catch (error) {
      expect(error).toBeInstanceOf(AiProductImportRequestError)
      const message = formatAiProductImportError(error as AiProductImportRequestError)
      expect(message).toContain('第3行 商品名称/商品链接：商品名称和链接组合已存在')
      expect(message).toContain('共 2 行，失败 2 行')
    }
  })
})
