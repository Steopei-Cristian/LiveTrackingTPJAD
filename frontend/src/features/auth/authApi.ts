import { api } from '../../api/http'
import { saveToken } from '../../auth/session'
import type { LoginRequest, LoginResponse } from '../../contracts/api'

/**
 * Logs in with `POST /api/auth/login` and stores the returned token as the current session.
 *
 * @param request - Email and password.
 * @returns The login response (token, user id and role).
 * @throws ApiError with status 401 for wrong credentials, or status 0 when the server is unreachable.
 */
export async function login(request: LoginRequest): Promise<LoginResponse> {
  const response = await api<LoginResponse>('/api/auth/login', {
    method: 'POST',
    body: request,
  })
  saveToken(response.token)
  return response
}
