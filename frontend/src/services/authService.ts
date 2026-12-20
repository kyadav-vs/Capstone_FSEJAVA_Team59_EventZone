import { writeSession } from './session.ts'
import type { AuthUser, LoginRequest, RegisterRequest, Role } from '../types/user.ts'
import apiClient from './apiClient.ts'
import { setToken } from './tokenStorage.ts'

// Spring Boot AuthController (/api/auth). Errors come back as the standard ApiError body,
// and getErrorMessage() shows its message in the dialog.

/** POST /api/auth/register → 201 with no body. New accounts are always attendees. */
export async function register(request: RegisterRequest): Promise<AuthUser> {
  await apiClient.post('/auth/register', request)
  const email = request.email.trim().toLowerCase()
  return { id: email, name: request.name.trim(), email, role: 'ATTENDEE' }
}

/**
 * POST /api/auth/login with { email, password_hash, role } → { token }.
 * The backend names the plain-text password field password_hash, and the role must match the account's role.
 * The user's email and role are read from the token.
 */
export async function login(request: LoginRequest): Promise<AuthUser> {
  const { data } = await apiClient.post<{ token: string }>('/auth/login', {
    email: request.email,
    password_hash: request.password,
    role: request.role,
  })
  const user = userFromToken(data.token)
  setToken(data.token)
  writeSession(user)
  return user
}

/** POST /api/auth/logout revokes the token on the server. Always clears the local login, even if that call fails. */
export async function logout(): Promise<void> {
  try {
    await apiClient.post('/auth/logout')
  } catch {
    // Token already expired or server unreachable: nothing left to revoke.
  } finally {
    setToken(null)
    writeSession(null)
  }
}

interface TokenClaims {
  sub: string
  roles?: string[]
}

/** Reads the JWT payload (no signature check: the backend verifies the token on every request). */
function userFromToken(token: string): AuthUser {
  const payload = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/')
  const json = decodeURIComponent(
    Array.from(atob(payload), (c) => '%' + c.charCodeAt(0).toString(16).padStart(2, '0')).join(''),
  )
  const claims = JSON.parse(json) as TokenClaims
  const role = (claims.roles?.[0] ?? 'ATTENDEE') as Role
  // The token has no name claim yet, so show the part of the email before the @.
  return { id: claims.sub, name: claims.sub.split('@')[0], email: claims.sub, role }
}
