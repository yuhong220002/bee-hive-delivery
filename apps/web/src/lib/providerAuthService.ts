import { requestJson as apiRequestJson } from './api'

export type ProviderAuthSummary = {
  id: string
  tenantId: string
  providerCode: string
  authType: string
  authPayloadMasked: string
  status: 'ENABLED' | 'DISABLED'
  description: string | null
  createdTime: string | null
  updatedTime: string | null
}

export type ProviderInfo = {
  id: string
  tenantId: string
  providerCode: string
  providerType: string
  baseUrl: string | null
  docUrl: string | null
  timeoutSeconds: number
  status: 'ENABLED' | 'DISABLED'
  description: string | null
  createdTime: string | null
  updatedTime: string | null
}

export class ProviderAuthRequestError extends Error {
  readonly status: number

  constructor(message: string, status: number) {
    super(message)
    this.name = 'ProviderAuthRequestError'
    this.status = status
  }
}

async function requestJson<T>(path: string, options: RequestInit = {}): Promise<T> {
  try {
    return await apiRequestJson<T>(path, options)
  } catch (error) {
    if (error instanceof Error) {
      throw new ProviderAuthRequestError(error.message, 'status' in error ? (error as { status: number }).status : 500)
    }
    throw new ProviderAuthRequestError('请求失败', 500)
  }
}

export async function listProviderAuths(): Promise<ProviderAuthSummary[]> {
  return requestJson<ProviderAuthSummary[]>('/api/v1/ai/provider-auths', {
    method: 'GET',
  })
}

export async function listProviders(): Promise<ProviderInfo[]> {
  return requestJson<ProviderInfo[]>('/api/v1/ai/providers', {
    method: 'GET',
  })
}

export async function createProviderAuth(providerCode: string, authPayload: string, description?: string): Promise<ProviderAuthSummary> {
  return requestJson<ProviderAuthSummary>('/api/v1/ai/provider-auths', {
    method: 'POST',
    body: JSON.stringify({
      providerCode,
      authType: 'API_KEY',
      authPayload,
      description: description ?? null,
    }),
  })
}

export async function updateProviderAuth(id: string, authPayload: string, description?: string): Promise<ProviderAuthSummary> {
  return requestJson<ProviderAuthSummary>(`/api/v1/ai/provider-auths/${id}`, {
    method: 'PUT',
    body: JSON.stringify({
      authPayload,
      description: description ?? null,
    }),
  })
}

export async function updateProviderAuthStatus(id: string, status: 'ENABLED' | 'DISABLED'): Promise<ProviderAuthSummary> {
  return requestJson<ProviderAuthSummary>(`/api/v1/ai/provider-auths/${id}/status`, {
    method: 'PATCH',
    body: JSON.stringify({
      status,
    }),
  })
}
