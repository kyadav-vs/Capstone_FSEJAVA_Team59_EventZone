import { createContext } from 'react'
import type { AuthUser } from '../types/user.ts'

export interface AuthContextValue {
  /** Logged-in user, or null for a guest. */
  user: AuthUser | null
  /** Sprint 2: call after a successful POST /api/auth/login (also store the JWT). */
  login: (user: AuthUser) => void
  logout: () => void
}

export const AuthContext = createContext<AuthContextValue | null>(null)
