import { resolveUrl } from './api'

const LOCAL_AUTH_STORAGE_KEY = 'web.auth.remembered'
const SESSION_AUTH_STORAGE_KEY = 'web.auth.session'

type ApiResponse<T> = {
  code: number
  message: string
  data: T
}

type LoginUser = {
  id: string
  username: string
  nickname: string | null
  role?: string
  roleId: string
  permissions: string[]
  tenantId: string
}

type LoginResponseData = {
  token: string
  user: LoginUser
}

export type AuthSession = {
  token: string
  user: LoginUser
}

export class AuthError extends Error {
  readonly status: number

  constructor(message: string, status = 500) {
    super(message)
    this.name = 'AuthError'
    this.status = status
  }
}

type JwtPayload = {
  exp?: number
}

function readStorage(storage: Storage | undefined, key: string) {
  if (!storage) {
    return null
  }

  return storage.getItem(key)
}

function parseSession(rawSession: string | null) {
  if (!rawSession) {
    return null
  }

  try {
    const parsed = JSON.parse(rawSession) as Partial<AuthSession>
    if (!parsed.token || !parsed.user?.tenantId || !parsed.user?.username || !parsed.user?.id || !Array.isArray(parsed.user.permissions)) {
      return null
    }

    return {
      token: parsed.token,
      user: {
        id: parsed.user.id,
        username: parsed.user.username,
        nickname: parsed.user.nickname ?? null,
        role: parsed.user.role,
        roleId: parsed.user.roleId ?? '',
        permissions: parsed.user.permissions,
        tenantId: parsed.user.tenantId,
      },
    } satisfies AuthSession
  } catch {
    return null
  }
}

function parseJwtPayload(token: string): JwtPayload | null {
  const parts = token.split('.')
  if (parts.length < 2) {
    return null
  }

  try {
    const base64 = parts[1].replace(/-/g, '+').replace(/_/g, '/')
    const padded = base64.padEnd(Math.ceil(base64.length / 4) * 4, '=')
    const decoded = window.atob(padded)
    return JSON.parse(decoded) as JwtPayload
  } catch {
    return null
  }
}

function isTokenExpired(token: string) {
  const payload = parseJwtPayload(token)
  if (!payload?.exp) {
    return false
  }

  const nowInSeconds = Math.floor(Date.now() / 1000)
  return payload.exp <= nowInSeconds
}

function saveSession(key: string, session: AuthSession, persistent: boolean) {
  const storage = persistent ? window.localStorage : window.sessionStorage
  storage.setItem(key, JSON.stringify(session))
}

function clearBrokenSession() {
  if (typeof window === 'undefined') {
    return
  }

  window.localStorage.removeItem(LOCAL_AUTH_STORAGE_KEY)
  window.sessionStorage.removeItem(SESSION_AUTH_STORAGE_KEY)
}

export function getAuthSession() {
  if (typeof window === 'undefined') {
    return null
  }

  const rememberedSession = parseSession(readStorage(window.localStorage, LOCAL_AUTH_STORAGE_KEY))
  if (rememberedSession) {
    if (isTokenExpired(rememberedSession.token)) {
      clearBrokenSession()
      return null
    }
    return rememberedSession
  }

  const session = parseSession(readStorage(window.sessionStorage, SESSION_AUTH_STORAGE_KEY))
  if (session) {
    if (isTokenExpired(session.token)) {
      clearBrokenSession()
      return null
    }
    return session
  }

  clearBrokenSession()
  return null
}

export function isAuthenticated() {
  return getAuthSession() !== null
}

export function persistAuthSession(session: AuthSession, rememberMe: boolean) {
  if (typeof window === 'undefined') {
    return
  }

  clearBrokenSession()
  saveSession(rememberMe ? LOCAL_AUTH_STORAGE_KEY : SESSION_AUTH_STORAGE_KEY, session, rememberMe)
}

export function clearAuthSession() {
  clearBrokenSession()
}

type AuthorizationHeaders = {
  Authorization?: string
  'X-Tenant-Id'?: string
}

export function getAuthorizationHeaders(): AuthorizationHeaders {
  const session = getAuthSession()
  if (!session) {
    return {}
  }

  const headers: HeadersInit = {}
  ;(headers as Record<string, string>).Authorization = `Bearer ${session.token}`
  ;(headers as Record<string, string>)['X-Tenant-Id'] = session.user.tenantId

  return headers
}

export function getWebSocketAuthPayload() {
  const session = getAuthSession()
  if (!session) {
    return null
  }

  return {
    token: session.token,
  }
}

export async function loginWithPassword(username: string, password: string) {
  let response: Response

  try {
    response = await fetch(resolveUrl('/api/admin/v1/auth/login'), {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
      },
      body: JSON.stringify({ username, password }),
    })
  } catch (error) {
    throw new AuthError('登录服务暂不可用，请检查网络或稍后重试', error instanceof Error ? 0 : 500)
  }

  const contentType = response.headers.get('content-type')
  const payload = contentType?.includes('application/json')
    ? await response.json() as ApiResponse<LoginResponseData>
    : null

  if (!response.ok || payload?.code !== 0 || !payload.data?.token || !payload.data?.user?.tenantId) {
    throw new AuthError(payload?.message || '登录失败，请稍后重试', response.status)
  }

  return {
    token: payload.data.token,
    user: {
      ...payload.data.user,
      nickname: payload.data.user.nickname ?? null,
      permissions: payload.data.user.permissions ?? [],
      roleId: payload.data.user.roleId ?? '',
    },
  } satisfies AuthSession
}
