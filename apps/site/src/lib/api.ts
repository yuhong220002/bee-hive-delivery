/**
 * Centralized API module.
 * All HTTP requests go through here. Host controlled by VITE_API_BASE_URL.
 */

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL as string | undefined

/**
 * Resolve a relative path to a full URL.
 * Dev: if VITE_API_BASE_URL is set, prepend it; otherwise use relative (relies on vite proxy).
 * Prod: always uses VITE_API_BASE_URL.
 */
export function resolveUrl(path: string): string {
  const base = API_BASE_URL?.trim()
  if (!base) return path
  return `${base.replace(/\/$/, '')}${path}`
}
