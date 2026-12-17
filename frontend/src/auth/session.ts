import type { Role } from '../contracts/api'

/** localStorage key holding the JWT. */
const KEY = 'livetracking.token'

/** The signed-in user, decoded from the stored JWT. */
export interface Session {
  /** The raw JWT, sent as the bearer token. */
  token: string
  /** Id of the auth user (the JWT `sub` claim). */
  userId: string
  /** Role claim of the token. */
  role: Role
  /** Expiry time of the token (the `exp` claim), in epoch seconds. */
  expiresAt: number
}

/**
 * Stores the JWT from a successful login so later requests and page reloads stay signed in.
 *
 * @param token - The JWT returned by the login endpoint.
 */
export function saveToken(token: string): void {
  localStorage.setItem(KEY, token)
}

/** Removes the stored token, which signs the user out. */
export function clearSession(): void {
  localStorage.removeItem(KEY)
}

/**
 * Reads the current login from the stored token. The signature is not verified here; the backend
 * does that on every request.
 *
 * @returns The session, or null when there is no token, it is malformed, or it has expired.
 */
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

/** Decodes the JWT payload (base64url JSON) into its claims, or null when it is not valid. */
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
