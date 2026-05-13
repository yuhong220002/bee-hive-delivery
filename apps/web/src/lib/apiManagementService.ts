import { requestJson } from './api'

export type SyncFrequency = 'DAILY' | 'HOURLY' | 'MANUAL'
export type ApiStatus = 'ACTIVE' | 'INACTIVE' | 'ERROR'
export type SyncStatus = 'SUCCESS' | 'FAILED' | 'RUNNING'

export type ApiConfig = {
  id: string
  name: string
  sourceCompany: string
  baseUrl: string
  apiKey: string
  apiSecret: string
  syncFrequency: SyncFrequency
  syncTime: string
  dataTypes: string[]
  lastSyncAt: string | null
  lastSyncStatus: SyncStatus | null
  status: ApiStatus
  remark: string
  createdAt: string
  updatedAt: string
}

export type ApiConfigForm = {
  name: string
  sourceCompany: string
  baseUrl: string
  apiKey: string
  apiSecret: string
  syncFrequency: SyncFrequency
  syncTime: string
  dataTypes: string[]
  status: ApiStatus
  remark: string
}

export async function listApiConfigs(): Promise<ApiConfig[]> {
  return requestJson<ApiConfig[] | null | undefined>('/api/admin/v1/api-configs')
    .then((items) => (Array.isArray(items) ? items : []))
}

export async function createApiConfig(form: ApiConfigForm): Promise<ApiConfig> {
  return requestJson<ApiConfig>('/api/admin/v1/api-configs', {
    method: 'POST',
    body: JSON.stringify(form),
  })
}

export async function updateApiConfig(id: string, form: ApiConfigForm): Promise<ApiConfig> {
  return requestJson<ApiConfig>(`/api/admin/v1/api-configs/${id}`, {
    method: 'PUT',
    body: JSON.stringify(form),
  })
}

export async function deleteApiConfig(id: string): Promise<void> {
  await requestJson<void>(`/api/admin/v1/api-configs/${id}`, {
    method: 'DELETE',
  })
}

export async function testApiConnection(id: string): Promise<{ success: boolean; message: string; latencyMs: number }> {
  return requestJson(`/api/admin/v1/api-configs/${id}/test`, {
    method: 'POST',
  })
}

export async function triggerSync(id: string): Promise<{ success: boolean; message: string }> {
  return requestJson(`/api/admin/v1/api-configs/${id}/sync`, {
    method: 'POST',
  })
}
