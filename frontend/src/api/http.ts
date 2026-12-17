import { clearSession, getSession } from '../auth/session'
import { config } from '../config'
import { paths } from '../app/paths'

/** A non-2xx answer from the backend, carrying the message from its ErrorResponse body. */
export class ApiError extends Error {
  /** HTTP status code of the response, or 0 when the server could not be reached. */
  readonly status: number

  /**
   * @param status - HTTP status code, or 0 for a network failure.
   * @param message - Text for the user: the backend's `message`, or a generic fallback.
   */
  constructor(status: number, message: string) {
    super(message)
    this.name = 'ApiError'
    this.status = status
  }
}

/** Options for {@link api}. */
export interface ApiOptions {
  /** HTTP method; defaults to `GET`. */
  method?: 'GET' | 'POST' | 'PUT' | 'DELETE'
  /** Value sent as a JSON body (with `Content-Type: application/json`); omit for no body. */
  body?: unknown
}

/**
 * Calls the gateway with the stored token. Resolves with the parsed JSON body, or undefined for
 * an empty one. Rejects with ApiError. A 401 also clears the session and returns to the login page.
 *
 * @typeParam T - Expected shape of the JSON response body (not validated at runtime).
 * @param path - Gateway path including the query string, such as `/api/vehicles`.
 * @param options - Method and JSON body; see {@link ApiOptions}.
 * @returns The parsed response body; `undefined` when the body is empty (for example a 204).
 * @throws ApiError with `status` 0 when the server cannot be reached, or with the HTTP status and
 *   the backend's `message` for any non-2xx answer. A 401 on any path except the login call also
 *   clears the session and redirects to the login page before the error is thrown.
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

/** Parses JSON, returning undefined instead of throwing on malformed text. */
function safeParse(text: string): unknown {
  try {
    return JSON.parse(text)
  } catch {
    return undefined
  }
}

/** Extracts a non-empty string `message` field from an ErrorResponse-like body. */
function messageOf(body: unknown): string | undefined {
  if (typeof body === 'object' && body !== null && 'message' in body) {
    const message = (body as { message: unknown }).message
    if (typeof message === 'string' && message) return message
  }
  return undefined
}
