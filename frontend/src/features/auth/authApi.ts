import { api } from '../../api/http'
import { saveToken } from '../../auth/session'
import type { LoginRequest, LoginResponse } from '../../contracts/api'

export async function login(request: LoginRequest): Promise<LoginResponse> {
  const response = await api<LoginResponse>('/api/auth/login', {
    method: 'POST',
    body: request,
  })
  saveToken(response.token)
  return response
}
