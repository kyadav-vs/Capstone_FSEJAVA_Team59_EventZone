import axios from 'axios'
import type { ApiError } from '../types/api.ts'
import { ServiceError } from './serviceError.ts'
import { SESSION_EXPIRED_EVENT, writeSession } from './session.ts'
import { getToken, setToken } from './tokenStorage.ts'

/** One shared HTTP client. All API calls should use this. */
const apiClient = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL ?? 'http://localhost:8080/api',
  headers: { 'Content-Type': 'application/json' },
})

// Send the JWT from login on every request (the backend rejects protected calls without it).
apiClient.interceptors.request.use((config) => {
  const token = getToken()
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

// The login token lasts 15 minutes. When the backend answers 401, clear the login so the app asks to log in again.
apiClient.interceptors.response.use(undefined, (error: unknown) => {
  if (!axios.isAxiosError(error) || error.response?.status !== 401 || !error.config) throw error
  const { config } = error
  const url = config.url ?? ''
  // A 401 from login means a wrong password; logout clears the login by itself.
  if (url.startsWith('/auth/')) throw error

  const sentToken = String(config.headers.Authorization ?? '').replace('Bearer ', '')
  const currentToken = getToken() ?? ''
  if (sentToken === currentToken) {
    setToken(null)
    writeSession(null)
    window.dispatchEvent(new Event(SESSION_EXPIRED_EVENT))
  }

  // Public pages work without a login, but the backend rejects an expired token there too: try once more without it.
  const isPublic = config.method === 'get' && /^\/(events|categories)(\/|$)/.test(url)
  if (isPublic && sentToken) {
    config.headers.delete('Authorization')
    return apiClient.request(config)
  }
  throw error
})

/** Turns any error into a message that is safe to show the user. */
export function getErrorMessage(error: unknown): string {
  if (error instanceof ServiceError) {
    return error.message
  }
  if (axios.isAxiosError<ApiError>(error)) {
    return error.response?.data?.message ?? 'Unable to reach the server'
  }
  return 'Something went wrong, please try again'
}

export default apiClient
