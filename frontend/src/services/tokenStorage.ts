/** The JWT from POST /api/auth/login, kept in localStorage so a refresh stays logged in. */

const TOKEN_KEY = 'eventzone.token'

export function getToken(): string | null {
  return localStorage.getItem(TOKEN_KEY)
}

export function setToken(token: string | null): void {
  if (token) localStorage.setItem(TOKEN_KEY, token)
  else localStorage.removeItem(TOKEN_KEY)
}
