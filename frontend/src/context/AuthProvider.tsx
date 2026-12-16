import { useMemo, useState, type ReactNode } from 'react'
import { readSession, writeSession } from '../mocks/db.ts'
import type { AuthUser } from '../types/user.ts'
import { AuthContext } from './AuthContext.ts'

interface AuthProviderProps {
  children: ReactNode
  /** Only for tests: start already logged in as this user (or as a guest with null). */
  initialUser?: AuthUser | null
}

// Holds who is logged in. The user is remembered in localStorage, so a refresh keeps you logged in.
// When the real API is connected, also store the JWT here.
function AuthProvider({ children, initialUser }: AuthProviderProps) {
  const [user, setUser] = useState<AuthUser | null>(() => {
    if (initialUser !== undefined) {
      writeSession(initialUser)
      return initialUser
    }
    return readSession()
  })

  const value = useMemo(
    () => ({
      user,
      login: (u: AuthUser) => {
        writeSession(u)
        setUser(u)
      },
      logout: () => {
        writeSession(null)
        setUser(null)
      },
    }),
    [user],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export default AuthProvider
