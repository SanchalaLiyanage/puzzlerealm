import axios, { type AxiosError } from 'axios'
import { ensureCsrfToken } from './csrf'

export type ApiError = {
  status?: number
  message: string
  /** Machine-readable code from the backend's ProblemDetail (e.g. INVALID_CREDENTIALS). */
  code?: string
}

type ProblemBody = { detail?: string; message?: string; code?: string }

const baseURL = import.meta.env.VITE_API_BASE_URL

if (!baseURL) {
  console.warn('VITE_API_BASE_URL is not configured. API calls will use the current origin.')
}

export const httpClient = axios.create({
  baseURL,
  withCredentials: true,
  // The frontend (5173) and API (8080) use different ports in development.
  // Axios only mirrors XSRF cookies for same-origin requests unless enabled.
  withXSRFToken: true,
  xsrfCookieName: 'XSRF-TOKEN',
  xsrfHeaderName: 'X-XSRF-TOKEN',
})

httpClient.interceptors.request.use(async (config) => {
  const method = config.method?.toLowerCase()
  if (method && !['get', 'head', 'options'].includes(method)) {
    await ensureCsrfToken(baseURL)
  }
  return config
})

type UnauthorizedListener = () => void
let unauthorizedListener: UnauthorizedListener | undefined

/** Registers the single handler invoked when an established session is rejected (expired/revoked). */
export function onSessionExpired(listener: UnauthorizedListener) {
  unauthorizedListener = listener
  return () => {
    if (unauthorizedListener === listener) unauthorizedListener = undefined
  }
}

// Endpoints where a 401 is an expected answer, not an expired session.
const ANONYMOUS_AUTH_PATHS = [
  '/api/v1/auth/login',
  '/api/v1/auth/register',
  '/api/v1/auth/me',
  '/api/v1/auth/logout',
]

httpClient.interceptors.response.use(
  (response) => response,
  (error: unknown) => {
    if (axios.isAxiosError(error) && error.response?.status === 401) {
      const url = error.config?.url ?? ''
      if (!ANONYMOUS_AUTH_PATHS.some((path) => url.endsWith(path))) unauthorizedListener?.()
    }
    return Promise.reject(error)
  },
)

export function toApiError(error: unknown): ApiError {
  if (axios.isAxiosError(error)) {
    const response = error as AxiosError<ProblemBody>
    const body = response.response?.data
    return {
      status: response.response?.status,
      code: typeof body === 'object' ? body?.code : undefined,
      message:
        (typeof body === 'object' ? (body?.detail ?? body?.message) : undefined) ??
        (response.response
          ? 'The request could not be completed.'
          : 'Unable to reach the Puzzle Realm server.'),
    }
  }

  return { message: 'An unexpected error occurred.' }
}

/** True when an error came from an HTTP exchange; lets features avoid importing axios themselves. */
export function isHttpError(error: unknown): boolean {
  return axios.isAxiosError(error)
}
