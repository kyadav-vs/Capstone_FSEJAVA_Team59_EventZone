import { createContext } from 'react'
import type { AuthUser } from '../types/user.ts'

export interface OpenLoginOptions {
  /** Page to open after an attendee logs in (e.g. the protected page they asked for). */
  redirectTo?: string
  /** Called after a successful login, e.g. to continue a booking. */
  onSuccess?: (user: AuthUser) => void
  /** Pre-fill the email field. */
  email?: string
}

export interface AuthDialogContextValue {
  openLogin: (options?: OpenLoginOptions) => void
  openRegister: () => void
  close: () => void
}

export const AuthDialogContext = createContext<AuthDialogContextValue | null>(null)
