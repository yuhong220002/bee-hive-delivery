import { requestJson as apiRequestJson } from './api'

export type ModelsDevSyncStatus = {
  lastExecutedAt: string | null
  lastEtag: string | null
  lastStatus: string | null
}

export type ModelsDevSyncSummary = {
  status: string
  providersAdded: number
  providersUpdated: number
  providersMissingFromUpstream: number
  providersSkippedManual: number
  modelsAdded: number
  modelsUpdated: number
  modelsMissingFromUpstream: number
  modelsSkippedManual: number
  durationMs: number
  message: string
  executedAt: string | null
}

export class ModelsDevSyncRequestError extends Error {
  readonly status: number

  constructor(message: string, status: number) {
    super(message)
    this.name = 'ModelsDevSyncRequestError'
    this.status = status
  }
}

async function requestJson<T>(path: string, options: RequestInit = {}): Promise<T> {
  try {
    return await apiRequestJson<T>(path, options)
  } catch (error) {
    if (error instanceof Error) {
      throw new ModelsDevSyncRequestError(error.message, 'status' in error ? (error as { status: number }).status : 500)
    }
    throw new ModelsDevSyncRequestError('请求失败', 500)
  }
}

function normalizeStatus(data: ModelsDevSyncStatus | null | undefined): ModelsDevSyncStatus {
  return {
    lastExecutedAt: data?.lastExecutedAt ?? null,
    lastEtag: data?.lastEtag ?? null,
    lastStatus: data?.lastStatus ?? null,
  }
}

function normalizeSummary(data: ModelsDevSyncSummary): ModelsDevSyncSummary {
  return {
    ...data,
    executedAt: data.executedAt ?? null,
  }
}

export async function getModelsDevSyncStatus(): Promise<ModelsDevSyncStatus> {
  return requestJson<ModelsDevSyncStatus | null | undefined>('/api/v1/ai/external-sync/status')
    .then(normalizeStatus)
}

export async function executeModelsDevSync(): Promise<ModelsDevSyncSummary> {
  return requestJson<ModelsDevSyncSummary>('/api/v1/ai/external-sync/execute', {
    method: 'POST',
  }).then(normalizeSummary)
}
