/** Error body returned by every backend API (matches backend ApiError). */
export interface ApiError {
  timestamp: string
  path: string
  error: string
  message: string
}
