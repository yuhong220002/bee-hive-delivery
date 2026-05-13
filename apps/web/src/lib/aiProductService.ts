import { fetchWithAuth, requestJson as apiRequestJson } from './api'

export type AiProductStatus = 'ACTIVE' | 'INACTIVE'
export type AiProductSource = 'MANUAL' | 'IMPORT'

export type AiProduct = {
  id: string
  photoAssetId: string | null
  photo: string | null
  name: string
  description: string
  pricing: string
  priceRedline: string
  creator: string
  updatedAt: string
  link: string
  triggerKeywords: string[]
  status: AiProductStatus
  source: AiProductSource
}

export type AiProductForm = {
  photoAssetId?: string | null
  imageObjectKey?: string | null
  imageOriginalFilename?: string | null
  name: string
  description: string
  pricingAmount: number
  priceRedlineAmount: number
  productLink: string
  triggerKeywords: string[]
}

export type AiProductImportError = {
  rowNumber: number
  field: string
  message: string
}

export type AiProductImportSummary = {
  totalRows: number
  successRows: number
  failedRows: number
}

export type AiProductImportResult = {
  items: AiProduct[]
  summary: AiProductImportSummary
  errors: AiProductImportError[]
}

export class AiProductImportRequestError extends Error {
  readonly result: AiProductImportResult

  constructor(message: string, result: AiProductImportResult) {
    super(message)
    this.name = 'AiProductImportRequestError'
    this.result = result
  }
}

export type AiProductImagePresign = {
  objectKey: string
  uploadUrl: string
  headers: Record<string, string>
  expireAt: number
  maxFileSize: number
}

export type AiProductImageAsset = {
  assetId: string
  url: string
  objectKey: string
  status: string
  originalFilename: string
}

function toProduct(item: {
  id: string
  photoAssetId?: string | null
  photo: string | null
  name: string
  description: string
  pricing: string
  priceRedline: string
  creator: string
  updatedAt: string
  link: string
  triggerKeywords?: string[] | null
  status: AiProductStatus
  source: AiProductSource
}): AiProduct {
  return {
    ...item,
    photoAssetId: item.photoAssetId ?? null,
    photo: item.photo ?? null,
    triggerKeywords: item.triggerKeywords ?? [],
  }
}

export async function listAiProducts(): Promise<AiProduct[]> {
  return apiRequestJson<AiProduct[] | null | undefined>('/api/admin/v1/ai-products')
    .then((items) => Array.isArray(items) ? items.map(toProduct) : [])
}

export async function createAiProduct(form: AiProductForm): Promise<AiProduct> {
  const payload = {
    name: form.name,
    description: form.description,
    imageObjectKey: form.imageObjectKey ?? null,
    imageOriginalFilename: form.imageOriginalFilename ?? null,
    pricingAmount: form.pricingAmount,
    priceRedlineAmount: form.priceRedlineAmount,
    productLink: form.productLink,
    triggerKeywords: form.triggerKeywords,
  }
  return apiRequestJson<AiProduct>('/api/admin/v1/ai-products', {
    method: 'POST',
    body: JSON.stringify(payload),
  }).then(toProduct)
}

export async function updateAiProduct(productId: string, form: AiProductForm): Promise<AiProduct> {
  const payload = {
    name: form.name,
    description: form.description,
    photoAssetId: form.photoAssetId ?? null,
    imageObjectKey: form.imageObjectKey ?? null,
    imageOriginalFilename: form.imageOriginalFilename ?? null,
    pricingAmount: form.pricingAmount,
    priceRedlineAmount: form.priceRedlineAmount,
    productLink: form.productLink,
    triggerKeywords: form.triggerKeywords,
  }
  return apiRequestJson<AiProduct>(`/api/admin/v1/ai-products/${productId}`, {
    method: 'PUT',
    body: JSON.stringify(payload),
  }).then(toProduct)
}

export async function deleteAiProduct(productId: string): Promise<void> {
  await apiRequestJson<void>(`/api/admin/v1/ai-products/${productId}`, {
    method: 'DELETE',
  })
}

export async function generateAiProductImagePresign(file: File): Promise<AiProductImagePresign> {
  return apiRequestJson<AiProductImagePresign>('/api/admin/v1/ai-products/images/presign', {
    method: 'POST',
    body: JSON.stringify({
      filename: file.name,
      contentType: file.type || 'application/octet-stream',
      fileSize: file.size,
    }),
  })
}

export function uploadAiProductImageToCos(
  presign: AiProductImagePresign,
  file: File,
  onProgress?: (progress: number) => void,
): Promise<void> {
  return new Promise((resolve, reject) => {
    const xhr = new XMLHttpRequest()
    xhr.open('PUT', presign.uploadUrl, true)
    Object.entries(presign.headers ?? {}).forEach(([key, value]) => {
      xhr.setRequestHeader(key, value)
    })
    xhr.upload.onprogress = (event) => {
      if (!onProgress || !event.lengthComputable) {
        return
      }
      onProgress(Math.min(100, Math.round((event.loaded / event.total) * 100)))
    }
    xhr.onerror = () => reject(new Error('图片上传失败'))
    xhr.onload = () => {
      if (xhr.status >= 200 && xhr.status < 300) {
        resolve()
        return
      }
      reject(new Error(`图片上传失败: ${xhr.status}`))
    }
    xhr.send(file)
  })
}

export async function importAiProducts(file: File): Promise<AiProductImportResult> {
  const formData = new FormData()
  formData.append('file', file)

  const response = await fetchWithAuth('/api/admin/v1/ai-products/import', {
    method: 'POST',
    body: formData,
  })

  const contentType = response.headers.get('content-type') || ''
  const isJson = contentType.includes('application/json') || contentType.includes('+json')
  const payload = isJson ? await response.json() as { code: number; message: string; data: AiProductImportResult } : null

  const items = Array.isArray(payload?.data?.items) ? payload.data.items : []
  const result = payload?.data
    ? {
        ...payload.data,
        items: items.map(toProduct),
        errors: Array.isArray(payload.data.errors) ? payload.data.errors : [],
      }
    : null

  if (!response.ok) {
    if (result) {
      throw new AiProductImportRequestError(payload?.message || '商品导入失败', result)
    }
    throw new Error(payload?.message || `API request failed: ${response.status}`)
  }

  if (!payload || !result) {
    throw new Error('服务端返回格式不正确')
  }

  if (payload.code !== 0) {
    throw new Error(payload.message || 'Request failed')
  }

  return result
}

export function parseAmountInput(value: string) {
  const trimmed = value.trim()
  if (!trimmed) {
    throw new Error('金额不能为空')
  }
  const normalized = trimmed.replace(/[¥,\s]/g, '')
  const amount = Number(normalized)
  if (!Number.isFinite(amount)) {
    throw new Error('金额格式不正确')
  }
  return amount
}

export function formatAiProductImportError(error: AiProductImportRequestError) {
  const lines = error.result.errors.map((item) => `第${item.rowNumber}行 ${item.field}：${item.message}`)
  const summary = `共 ${error.result.summary.totalRows} 行，失败 ${error.result.summary.failedRows} 行`
  return [error.message, summary, ...lines].join('\n')
}
