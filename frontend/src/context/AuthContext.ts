import { createContext } from 'react'
import type { AuthUser } from '../types/user.ts'

export interface AuthContextValue {
  /** Logged-in user, or null for a guest. */
  user: AuthUser | null
  /** Call after a successful login (when the API is connected, also store the JWT). */
  login: (user: AuthUser) => void
  logout: () => void
}

export const AuthContext = createContext<AuthContextValue | null>(null)
