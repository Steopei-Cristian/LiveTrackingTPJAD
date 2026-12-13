import { clearSession, getSession } from '../auth/session'
import { config } from '../config'
import { paths } from '../app/paths'

/** A non-2xx answer from the backend, carrying the message from its ErrorResponse body. */
export class ApiError extends Error {
  readonly status: number

  constructor(status: number, message: string) {
    super(message)
    this.name = 'ApiError'
    this.status = status
  }
}

export interface ApiOptions {
  method?: 'GET' | 'POST' | 'PUT' | 'DELETE'
  body?: unknown
}

/**
 * Calls the gateway with the stored token. Resolves with the parsed JSON body, or undefined for
 * an empty one. Rejects with ApiError. A 401 also clears the session and returns to the login page.
 */
export async function api<T>(path: string, options: ApiOptions = {}): Promise<T> {
  const session = getSession()
  const headers: Record<string, string> = {}
  if (session) headers.Authorization = `Bearer ${session.token}`
  if (options.body !== undefined) headers['Content-Type'] = 'application/json'

  let response: Response
  try {
    response = await fetch(`${config.apiUrl}${path}`, {
      method: options.method ?? 'GET',
      headers,
      body: options.body === undefined ? undefined : JSON.stringify(options.body),
    })
  } catch {
    throw new ApiError(0, 'The server could not be reached.')
  }

  if (response.status === 401 && path !== '/api/auth/login') {
    clearSession()
    window.location.assign(paths.login)
  }

  const text = await response.text()
  const body: unknown = text ? safeParse(text) : undefined

  if (!response.ok) {
    throw new ApiError(response.status, messageOf(body) ?? `Request failed (${response.status}).`)
  }
  return body as T
}

function safeParse(text: string): unknown {
  try {
    return JSON.parse(text)
  } catch {
    return undefined
  }
}

function messageOf(body: unknown): string | undefined {
  if (typeof body === 'object' && body !== null && 'message' in body) {
    const message = (body as { message: unknown }).message
    if (typeof message === 'string' && message) return message
  }
  return undefined
}
