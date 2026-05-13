import { afterEach, describe, expect, it, vi } from 'vitest'
import {
  ModelsDevSyncRequestError,
  executeModelsDevSync,
  getModelsDevSyncStatus,
} from './modelsDevSyncService'

const requestJsonMock = vi.hoisted(() => vi.fn())

vi.mock('./api', () => ({
  requestJson: requestJsonMock,
}))

describe('modelsDevSyncService', () => {
  afterEach(() => {
    vi.restoreAllMocks()
    requestJsonMock.mockReset()
  })

  it('should request sync status and normalize result', async () => {
    requestJsonMock.mockResolvedValue({
      lastExecutedAt: '2026-04-24T10:00:00Z',
      lastEtag: 'etag-1',
      lastStatus: 'SUCCESS',
    })

    await expect(getModelsDevSyncStatus()).resolves.toEqual({
      lastExecutedAt: '2026-04-24T10:00:00Z',
      lastEtag: 'etag-1',
      lastStatus: 'SUCCESS',
    })

    expect(requestJsonMock).toHaveBeenCalledWith('/api/v1/ai/external-sync/status', expect.anything())
  })

  it('should normalize null status fields', async () => {
    requestJsonMock.mockResolvedValue(null)

    await expect(getModelsDevSyncStatus()).resolves.toEqual({
      lastExecutedAt: null,
      lastEtag: null,
      lastStatus: null,
    })
  })

  it('should execute sync and return summary', async () => {
    requestJsonMock.mockResolvedValue({
      status: 'SUCCESS',
      providersAdded: 1,
      providersUpdated: 2,
      providersMissingFromUpstream: 3,
      providersSkippedManual: 4,
      modelsAdded: 5,
      modelsUpdated: 6,
      modelsMissingFromUpstream: 7,
      modelsSkippedManual: 8,
      durationMs: 321,
      message: '同步完成',
      executedAt: '2026-04-24T10:30:00Z',
    })

    await expect(executeModelsDevSync()).resolves.toMatchObject({
      status: 'SUCCESS',
      providersAdded: 1,
      modelsSkippedManual: 8,
      durationMs: 321,
      message: '同步完成',
      executedAt: '2026-04-24T10:30:00Z',
    })

    expect(requestJsonMock).toHaveBeenCalledWith('/api/v1/ai/external-sync/execute', { method: 'POST' })
  })

  it('should wrap errors as ModelsDevSyncRequestError', async () => {
    const error = new Error('同步正在进行中')
    Object.assign(error, { status: 409 })
    requestJsonMock.mockRejectedValue(error)

    await expect(executeModelsDevSync()).rejects.toMatchObject({
      name: 'ModelsDevSyncRequestError',
      message: '同步正在进行中',
    })
  })
})
