import type { Role } from '../contracts/api'

const KEY = 'livetracking.token'

export interface Session {
  token: string
  userId: string
  role: Role
  /** epoch seconds */
  expiresAt: number
}

export function saveToken(token: string): void {
  localStorage.setItem(KEY, token)
}

export function clearSession(): void {
  localStorage.removeItem(KEY)
}

/** The current login, or null when there is no token, it is malformed, or it has expired. */
export function getSession(): Session | null {
  const token = localStorage.getItem(KEY)
  if (!token) return null
  const claims = decodePayload(token)
  if (!claims) return null
  const { sub, role, exp } = claims
  if (typeof sub !== 'string' || typeof exp !== 'number') return null
  if (role !== 'DISPATCHER' && role !== 'DRIVER') return null
  if (exp * 1000 <= Date.now()) return null
  return { token, userId: sub, role, expiresAt: exp }
}

function decodePayload(token: string): Record<string, unknown> | null {
  const part = token.split('.')[1]
  if (!part) return null
  try {
    const base64 = part.replace(/-/g, '+').replace(/_/g, '/')
    const padded = base64.padEnd(Math.ceil(base64.length / 4) * 4, '=')
    const bytes = Uint8Array.from(atob(padded), (c) => c.charCodeAt(0))
    const parsed: unknown = JSON.parse(new TextDecoder().decode(bytes))
    return typeof parsed === 'object' && parsed !== null ? (parsed as Record<string, unknown>) : null
  } catch {
    return null
  }
}
