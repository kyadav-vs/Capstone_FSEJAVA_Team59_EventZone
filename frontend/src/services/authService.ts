import { delay, getDb, newId, saveDb, writeSession } from '../mocks/db.ts'
import type { AuthUser, LoginRequest, RegisterRequest } from '../types/user.ts'
import { ServiceError } from './serviceError.ts'

// MOCK: replace with apiClient.post('/auth/register' | '/auth/login' | '/auth/logout') when the API is ready.

export async function register(request: RegisterRequest): Promise<AuthUser> {
  const db = getDb()
  const email = request.email.trim().toLowerCase()
  await delay(null)
  if (db.users.some((u) => u.email === email)) {
    throw new ServiceError('CONFLICT', 'An account with this email already exists', '/api/auth/register')
  }
  const user = {
    id: newId('u'),
    name: request.name.trim(),
    email,
    password: request.password,
    role: 'ATTENDEE' as const,
    active: true,
    createdAt: new Date().toISOString(),
  }
  db.users.push(user)
  saveDb()
  return { id: user.id, name: user.name, email: user.email, role: user.role }
}

export async function login(request: LoginRequest): Promise<AuthUser> {
  const email = request.email.trim().toLowerCase()
  const user = getDb().users.find((u) => u.email === email && u.password === request.password)
  await delay(null)
  if (!user) {
    throw new ServiceError('UNAUTHORIZED', 'Invalid email or password', '/api/auth/login')
  }
  if (user.active === false) {
    throw new ServiceError('FORBIDDEN', 'Your account has been deactivated. Please contact the admin.', '/api/auth/login')
  }
  const authUser: AuthUser = { id: user.id, name: user.name, email: user.email, role: user.role }
  writeSession(authUser)
  return authUser
}

export async function logout(): Promise<void> {
  writeSession(null)
}
