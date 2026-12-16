import { ServiceError } from '../services/serviceError.ts'
import type { AuthUser, Role } from '../types/user.ts'
import { createSeedData, type MockDb } from './data.ts'

/**
 * Tiny in-browser "database" saved in localStorage, so changes survive a refresh.
 * Only the mock services use this. Delete the mocks folder when the real API is connected.
 */

const DB_KEY = 'eventzone.mockDb.v1'
export const SESSION_KEY = 'eventzone.session'

let cache: MockDb | null = null

export function getDb(): MockDb {
  if (!cache) {
    const saved = localStorage.getItem(DB_KEY)
    cache = saved ? (JSON.parse(saved) as MockDb) : createSeedData()
  }
  return cache
}

export function saveDb(): void {
  if (cache) localStorage.setItem(DB_KEY, JSON.stringify(cache))
}

/** Footer "Reset demo data" button (and tests). */
export function resetDb(): void {
  cache = createSeedData()
  saveDb()
}

/** Fake network delay so loading states are visible. Tests set it to 0. */
let delayMs = 400
export function setMockDelay(ms: number): void {
  delayMs = ms
}
export function delay<T>(value: T): Promise<T> {
  return new Promise((resolve) => setTimeout(() => resolve(value), delayMs))
}

export function newId(prefix: string): string {
  return `${prefix}-${Math.random().toString(36).slice(2, 10)}`
}

/** "EZ-8F3K2Q" */
export function newBookingRef(): string {
  const chars = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789'
  let ref = 'EZ-'
  for (let i = 0; i < 6; i++) ref += chars[Math.floor(Math.random() * chars.length)]
  return ref
}

/** Logged-in user saved at login (the real app will send the JWT instead). */
export function readSession(): AuthUser | null {
  const saved = localStorage.getItem(SESSION_KEY)
  return saved ? (JSON.parse(saved) as AuthUser) : null
}

export function writeSession(user: AuthUser | null): void {
  if (user) localStorage.setItem(SESSION_KEY, JSON.stringify(user))
  else localStorage.removeItem(SESSION_KEY)
}

/** Same checks as the backend CurrentUserService: 401 if not logged in, 403 if wrong role. */
export function requireRole(path: string, ...roles: Role[]): AuthUser {
  const session = readSession()
  const user = session && getDb().users.find((u) => u.id === session.id)
  if (!user) {
    throw new ServiceError('UNAUTHORIZED', 'Please log in to continue', path)
  }
  if (roles.length > 0 && !roles.includes(user.role)) {
    throw new ServiceError('FORBIDDEN', `Only ${roles.join(' or ')} can do this`, path)
  }
  return { id: user.id, name: user.name, email: user.email, role: user.role }
}
