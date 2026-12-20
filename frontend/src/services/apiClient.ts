import axios from 'axios'
import type { ApiError } from '../types/api.ts'
import { ServiceError } from './serviceError.ts'
import { getToken } from './tokenStorage.ts'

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
