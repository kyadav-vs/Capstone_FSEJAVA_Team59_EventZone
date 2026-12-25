import type { AuthUser } from '../types/user.ts'

/** The logged-in user, saved at login so a refresh keeps you logged in (the JWT is in tokenStorage.ts). */

export const SESSION_KEY = 'eventzone.session'

/** Sent on window when the backend no longer accepts the login (e.g. the token expired). */
export const SESSION_EXPIRED_EVENT = 'eventzone:session-expired'

export function readSession(): AuthUser | null {
  const saved = localStorage.getItem(SESSION_KEY)
  return saved ? (JSON.parse(saved) as AuthUser) : null
}

export function writeSession(user: AuthUser | null): void {
  if (user) localStorage.setItem(SESSION_KEY, JSON.stringify(user))
  else localStorage.removeItem(SESSION_KEY)
}
