import { cleanup, fireEvent, render, screen, waitFor, within } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import InternalModelSyncView from './InternalModelSyncView'

const {
  getModelsDevSyncStatusMock,
  executeModelsDevSyncMock,
} = vi.hoisted(() => ({
  getModelsDevSyncStatusMock: vi.fn(),
  executeModelsDevSyncMock: vi.fn(),
}))

vi.mock('@/lib/modelsDevSyncService', async () => {
  const actual = await vi.importActual<typeof import('@/lib/modelsDevSyncService')>('@/lib/modelsDevSyncService')
  return {
    ...actual,
    getModelsDevSyncStatus: getModelsDevSyncStatusMock,
    executeModelsDevSync: executeModelsDevSyncMock,
  }
})

describe('InternalModelSyncView', () => {
  beforeEach(() => {
    getModelsDevSyncStatusMock.mockReset()
    executeModelsDevSyncMock.mockReset()
    getModelsDevSyncStatusMock.mockResolvedValue({
      lastExecutedAt: null,
      lastEtag: null,
      lastStatus: null,
    })
  })

  afterEach(() => {
    cleanup()
  })

  it('should load status on mount and show empty state when no history exists', async () => {
    render(<InternalModelSyncView />)

    expect(screen.getByText('正在加载同步状态...')).toBeTruthy()

    await waitFor(() => {
      expect(getModelsDevSyncStatusMock).toHaveBeenCalledTimes(1)
      expect(screen.getByText('暂无历史同步记录')).toBeTruthy()
    })

    expect(screen.getByText('暂无执行 summary，请先手动触发一次同步。')).toBeTruthy()
  })

  it('should execute sync and render summary fields from backend response', async () => {
    getModelsDevSyncStatusMock
      .mockResolvedValueOnce({
        lastExecutedAt: null,
        lastEtag: null,
        lastStatus: null,
      })
      .mockResolvedValueOnce({
        lastExecutedAt: '2026-04-24T12:05:00Z',
        lastEtag: 'etag-2',
        lastStatus: 'SUCCESS',
      })
    executeModelsDevSyncMock.mockResolvedValue({
      status: 'SUCCESS',
      providersAdded: 1,
      providersUpdated: 2,
      providersMissingFromUpstream: 3,
      providersSkippedManual: 4,
      modelsAdded: 5,
      modelsUpdated: 6,
      modelsMissingFromUpstream: 7,
      modelsSkippedManual: 8,
      durationMs: 999,
      message: '同步完成',
      executedAt: '2026-04-24T12:00:00Z',
    })

    render(<InternalModelSyncView />)

    await waitFor(() => {
      expect(screen.getByText('暂无历史同步记录')).toBeTruthy()
    })

    fireEvent.click(screen.getByRole('button', { name: '立即同步' }))

    await waitFor(() => {
      expect(executeModelsDevSyncMock).toHaveBeenCalledTimes(1)
      expect(getModelsDevSyncStatusMock).toHaveBeenCalledTimes(2)
      expect(screen.getByText('providersAdded')).toBeTruthy()
      expect(screen.getByText('providersMissingFromUpstream')).toBeTruthy()
      expect(screen.getByText('modelsSkippedManual')).toBeTruthy()
      expect(screen.getByText('durationMs')).toBeTruthy()
      expect(screen.getByText('message')).toBeTruthy()
      expect(screen.getByText('同步完成')).toBeTruthy()
      expect(screen.getByText('2026-04-24T12:00:00Z')).toBeTruthy()
      expect(screen.getByText('2026-04-24T12:05:00Z')).toBeTruthy()
      expect(screen.getByText('etag-2')).toBeTruthy()
    })
  })

  it('should clear prior status error after execute succeeds and show refreshed status', async () => {
    const { ModelsDevSyncRequestError } = await import('@/lib/modelsDevSyncService')
    getModelsDevSyncStatusMock
      .mockRejectedValueOnce(new ModelsDevSyncRequestError('外部模型元数据同步失败', 500))
      .mockResolvedValueOnce({
        lastExecutedAt: '2026-04-24T13:00:00Z',
        lastEtag: 'etag-3',
        lastStatus: 'SUCCESS',
      })
    executeModelsDevSyncMock.mockResolvedValue({
      status: 'SUCCESS',
      providersAdded: 0,
      providersUpdated: 0,
      providersMissingFromUpstream: 0,
      providersSkippedManual: 0,
      modelsAdded: 0,
      modelsUpdated: 0,
      modelsMissingFromUpstream: 0,
      modelsSkippedManual: 0,
      durationMs: 12,
      message: 'No upstream changes detected.',
      executedAt: '2026-04-24T12:59:59Z',
    })

    render(<InternalModelSyncView />)

    await waitFor(() => {
      expect(screen.getByRole('alert').textContent).toContain('外部模型元数据同步失败')
      expect(screen.getByText('暂无法获取最近一次同步状态。')).toBeTruthy()
    })

    fireEvent.click(screen.getByRole('button', { name: '立即同步' }))

    await waitFor(() => {
      expect(screen.queryByRole('alert')).toBeNull()
      expect(getModelsDevSyncStatusMock).toHaveBeenCalledTimes(2)
      expect(screen.getByText('etag-3')).toBeTruthy()
    })

    const statusSection = screen.getByRole('heading', { name: '最近一次同步状态' }).closest('section')
    expect(statusSection).not.toBeNull()
    expect(within(statusSection as HTMLElement).getByText('2026-04-24T13:00:00Z')).toBeTruthy()
    expect(within(statusSection as HTMLElement).getByText('SUCCESS')).toBeTruthy()
  })

  it('should show 403 message when status query is forbidden', async () => {
    const { ModelsDevSyncRequestError } = await import('@/lib/modelsDevSyncService')
    getModelsDevSyncStatusMock.mockRejectedValue(new ModelsDevSyncRequestError('Only system tenant admin can execute external metadata sync', 403))

    render(<InternalModelSyncView />)

    await waitFor(() => {
      expect(screen.getByRole('alert').textContent).toContain('只有 system tenant 超级管理员可执行模型同步。')
    })
  })

  it('should show 409 message when execute is already running', async () => {
    const { ModelsDevSyncRequestError } = await import('@/lib/modelsDevSyncService')
    executeModelsDevSyncMock.mockRejectedValue(new ModelsDevSyncRequestError('同步正在进行中', 409))

    render(<InternalModelSyncView />)

    await waitFor(() => {
      expect(screen.getByText('暂无历史同步记录')).toBeTruthy()
    })

    fireEvent.click(screen.getByRole('button', { name: '立即同步' }))

    await waitFor(() => {
      expect(screen.getByRole('alert').textContent).toContain('同步正在进行中，请稍后再试。')
    })
  })

  it('should show 500 message when execute fails', async () => {
    const { ModelsDevSyncRequestError } = await import('@/lib/modelsDevSyncService')
    executeModelsDevSyncMock.mockRejectedValue(new ModelsDevSyncRequestError('外部模型元数据同步失败', 500))

    render(<InternalModelSyncView />)

    await waitFor(() => {
      expect(screen.getByText('暂无历史同步记录')).toBeTruthy()
    })

    fireEvent.click(screen.getByRole('button', { name: '立即同步' }))

    await waitFor(() => {
      expect(screen.getByRole('alert').textContent).toContain('外部模型元数据同步失败')
    })
  })
})
