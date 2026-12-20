import type { ReactNode } from 'react'
import type { AuthUser } from '../types/user.ts'
import AuthDialogProvider from './AuthDialogProvider.tsx'
import AuthProvider from './AuthProvider.tsx'
import ToastProvider from './ToastProvider.tsx'

interface AppProvidersProps {
  children: ReactNode
  /** Only for tests: start already logged in as this user. */
  initialUser?: AuthUser | null
}

/** All app-wide state in one place (logged-in user, toasts, login dialog). Must be inside a Router. */
function AppProviders({ children, initialUser }: AppProvidersProps) {
  return (
    <AuthProvider initialUser={initialUser}>
      <ToastProvider>
        <AuthDialogProvider>{children}</AuthDialogProvider>
      </ToastProvider>
    </AuthProvider>
  )
}

export default AppProviders
