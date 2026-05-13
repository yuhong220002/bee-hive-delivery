/**
 * Centralized API module.
 * All HTTP requests go through here. Host controlled by VITE_API_BASE_URL.
 */

import { getAuthSession, clearAuthSession, type AuthSession } from '../auth'
import { AuthError } from '../auth'

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL as string | undefined

/**
 * Resolve a relative path to a full URL.
 * In dev with Vite proxy: returns relative path (proxy forwards).
 * In dev without proxy / prod: prepends VITE_API_BASE_URL.
 */
export function resolveUrl(path: string): string {
  const base = API_BASE_URL?.trim()
  if (!base) return path
  return `${base.replace(/\/$/, '')}${path}`
}

export { resolveUrl as apiUrl }

const KICKED_CODE = 40101
const KICKED_MESSAGE = '您的账号已在其他设备登录，请重新登录'

export async function fetchWithAuth(url: string, options?: RequestInit): Promise<Response> {
  const session = getAuthSession()
  if (!session) {
    window.location.replace('/login')
    throw new Error('Not authenticated')
  }

  const headers = new Headers(options?.headers)
  headers.set('Authorization', `Bearer ${session.token}`)
  headers.set('X-Tenant-Id', session.user.tenantId)
  if (!headers.has('Content-Type')) {
    headers.set('Content-Type', 'application/json')
  }

  const response = await fetch(resolveUrl(url), { ...options, headers })

  if (response.status === 401) {
    let kicked = false
    try {
      const body = await response.json()
      if (body?.code === KICKED_CODE) {
        kicked = true
      }
    } catch {
      // body parse failed, treat as normal 401
    }
    clearAuthSession()
    window.location.replace(kicked ? '/login?kicked=1' : '/login')
    throw new AuthError(kicked ? KICKED_MESSAGE : '登录状态已失效，请重新登录', 401)
  }

  return response
}

export async function requestJson<T>(url: string, options?: RequestInit): Promise<T> {
  const response = await fetchWithAuth(url, options)
  const contentType = response.headers.get('content-type') || ''
  if (!contentType.includes('application/json')) {
    throw new Error('Response is not JSON')
  }
  const payload = await response.json() as { code: number; message: string; data: T }
  if (payload.code !== 0) {
    throw new Error(payload.message || '请求失败')
  }
  return payload.data
}
