import { useMemo, useState, type ReactNode } from 'react'
import type { AuthUser } from '../types/user.ts'
import { AuthContext } from './AuthContext.ts'

interface AuthProviderProps {
  children: ReactNode
  /** Only for tests: start already logged in as this user. */
  initialUser?: AuthUser | null
}

// Holds who is logged in. Sprint 2 will connect this to the real login API + JWT.
function AuthProvider({ children, initialUser = null }: AuthProviderProps) {
  const [user, setUser] = useState<AuthUser | null>(initialUser)

  const value = useMemo(
    () => ({
      user,
      login: (u: AuthUser) => setUser(u),
      logout: () => setUser(null),
    }),
    [user],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export default AuthProvider
