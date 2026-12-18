import type { ApiError } from '../types/api.ts'

/** Error thrown by the services. Carries the same body the backend sends ({ timestamp, path, error, message }). */
export class ServiceError extends Error {
  readonly body: ApiError

  constructor(error: string, message: string, path = '') {
    super(message)
    this.name = 'ServiceError'
    this.body = { timestamp: new Date().toISOString(), path, error, message }
  }
}
