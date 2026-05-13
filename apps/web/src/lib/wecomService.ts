/**
 * WeChat Work (企业微信) API service.
 * Handles binding, unbinding, and account list management.
 */

import { requestJson } from './api'

export type WecomAccount = {
  id: string
  name: string
  avatar?: string
  alias?: string
  onlineStatus: 'online' | 'offline'
  accountId: string
  managedAccount?: {
    name: string
    userId: string
  }
  boundAt: string
  lastActiveAt?: string
  personaId?: string
  replyStyle?: 'friendly' | 'professional'
}

export type WecomBindingResult = {
  success: boolean
  account?: WecomAccount
  message?: string
}

/**
 * Get the list of bound WeChat Work accounts.
 */
export async function getWecomAccounts(): Promise<WecomAccount[]> {
  return requestJson<WecomAccount[]>('/api/admin/v1/wecom/accounts')
}

/**
 * Bind a new WeChat Work account.
 * @param code - Authorization code from WeChat Work OAuth flow
 */
export async function bindWecomAccount(code: string): Promise<WecomBindingResult> {
  return requestJson<WecomBindingResult>('/api/admin/v1/wecom/bind', {
    method: 'POST',
    body: JSON.stringify({ code }),
  })
}

/**
 * Unbind a WeChat Work account.
 * @param accountId - The account ID to unbind
 */
export async function unbindWecomAccount(accountId: string): Promise<WecomBindingResult> {
  return requestJson<WecomBindingResult>('/api/admin/v1/wecom/unbind', {
    method: 'POST',
    body: JSON.stringify({ accountId }),
  })
}

/**
 * Get WeChat Work account config (persona & reply style).
 * @param accountId - The account ID
 */
export async function getWecomAccountConfig(
  accountId: string
): Promise<{ personaId: string | null; replyStyle: string | null }> {
  return requestJson<{ personaId: string | null; replyStyle: string | null }>(`/api/admin/v1/wecom/config/${encodeURIComponent(accountId)}`)
}

/**
 * Update WeChat Work account config (persona & reply style).
 * @param accountId - The account ID to update
 * @param config - The config to update
 */
export async function updateWecomAccountConfig(
  accountId: string,
  config: { personaId?: string; replyStyle?: string }
): Promise<{ success: boolean }> {
  return requestJson<{ success: boolean }>(`/api/admin/v1/wecom/config/${encodeURIComponent(accountId)}`, {
    method: 'PUT',
    body: JSON.stringify(config),
  })
}

/**
 * Get WeChat Work binding URL for OAuth redirect.
 * Returns the URL to redirect users to for WeChat Work authorization.
 */
export function getWecomOAuthUrl(): string {
  const redirectUri = encodeURIComponent(
    `${window.location.origin}/wechat/callback`
  )
  return `https://open.work.weixin.qq.com/wwopen/sso/ww_sso_bind_callback?redirect_uri=${redirectUri}`
}

/**
 * Initiate WeChat Work binding by redirecting to OAuth flow.
 */
export function initiateWecomBind(): void {
  const oauthUrl = getWecomOAuthUrl()
  // Open WeChat Work OAuth in a popup window
  const width = 600
  const height = 700
  const left = window.screenX + (window.outerWidth - width) / 2
  const top = window.screenY + (window.outerHeight - height) / 2
  window.open(
    oauthUrl,
    'wecom_bind',
    `width=${width},height=${height},left=${left},top=${top},toolbar=no,menubar=no`
  )
}
