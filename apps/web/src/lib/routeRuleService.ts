import { requestJson } from './api'

export type MatchType = 'EXACT' | 'KEYWORD' | 'REGEX'
export type RouteTarget = 'TRANSFER_HUMAN' | 'FIXED_REPLY'

export type RouteRule = {
  id: string
  matchType: MatchType
  matchPattern: string
  routeTarget: RouteTarget
  replyContent: string
  enabled: boolean
  createdAt: string
  updatedAt: string
}

export type RouteRuleForm = {
  matchType: MatchType
  matchPattern: string
  routeTarget: RouteTarget
  replyContent: string
  enabled: boolean
}

export async function listRouteRules(): Promise<RouteRule[]> {
  return requestJson<RouteRule[] | null | undefined>('/api/admin/v1/route-rules')
    .then((items) => (Array.isArray(items) ? items : []))
}

export async function createRouteRule(form: RouteRuleForm): Promise<RouteRule> {
  return requestJson<RouteRule>('/api/admin/v1/route-rules', {
    method: 'POST',
    body: JSON.stringify(form),
  })
}

export async function updateRouteRule(id: string, form: RouteRuleForm): Promise<RouteRule> {
  return requestJson<RouteRule>(`/api/admin/v1/route-rules/${id}`, {
    method: 'PUT',
    body: JSON.stringify(form),
  })
}

export async function deleteRouteRule(id: string): Promise<void> {
  await requestJson<void>(`/api/admin/v1/route-rules/${id}`, {
    method: 'DELETE',
  })
}
