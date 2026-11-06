import axios from 'axios'

let bootstrapRequest: Promise<void> | undefined

/**
 * Spring Security issues the readable XSRF-TOKEN cookie from this endpoint.
 * Axios copies it into the X-XSRF-TOKEN header for subsequent unsafe requests.
 */
export function ensureCsrfToken(baseURL: string): Promise<void> {
  bootstrapRequest ??= axios
    .get('/api/v1/auth/csrf', { baseURL, withCredentials: true })
    .then(() => undefined)
    .catch((error: unknown) => {
      bootstrapRequest = undefined
      throw error
    })

  return bootstrapRequest
}
