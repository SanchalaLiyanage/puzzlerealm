import { httpClient } from '../../../api/httpClient'
import type { AuthUser, LoginRequest, RegisterRequest } from '../types'

function isAuthUser(value: unknown): value is AuthUser {
  return typeof value === 'object' && value !== null && 'username' in value && 'displayName' in value
}

export const authApi = {
  login: async (request: LoginRequest) => (await httpClient.post<AuthUser>('/api/v1/auth/login', request)).data,
  register: async (request: RegisterRequest) => (await httpClient.post<AuthUser>('/api/v1/auth/register', request)).data,
  me: async (): Promise<AuthUser | null> => {
    const { data } = await httpClient.get<unknown>('/api/v1/auth/me')
    // Guard against non-API responses (e.g. an HTML fallback page) being mistaken for a session.
    return isAuthUser(data) ? data : null
  },
  logout: async () => { await httpClient.post('/api/v1/auth/logout') },
}
