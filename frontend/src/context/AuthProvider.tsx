import { useEffect, useMemo, useState, type ReactNode } from 'react'
import { readSession, SESSION_EXPIRED_EVENT, writeSession } from '../services/session.ts'
import { setToken } from '../services/tokenStorage.ts'
import type { AuthUser } from '../types/user.ts'
import { AuthContext } from './AuthContext.ts'

interface AuthProviderProps {
  children: ReactNode
  /** Only for tests: start already logged in as this user (or as a guest with null). */
  initialUser?: AuthUser | null
}

// Holds who is logged in. The user is remembered in localStorage, so a refresh keeps you logged in.
// The JWT itself is kept by services/tokenStorage.ts and sent by apiClient.
function AuthProvider({ children, initialUser }: AuthProviderProps) {
  const [user, setUser] = useState<AuthUser | null>(() => {
    if (initialUser !== undefined) {
      writeSession(initialUser)
      return initialUser
    }
    return readSession()
  })

  // apiClient sends this when the backend answers 401. Protected pages then open the Login dialog (RequireRole).
  useEffect(() => {
    const onExpired = () => setUser(null)
    window.addEventListener(SESSION_EXPIRED_EVENT, onExpired)
    return () => window.removeEventListener(SESSION_EXPIRED_EVENT, onExpired)
  }, [])

  const value = useMemo(
    () => ({
      user,
      login: (u: AuthUser) => {
        writeSession(u)
        setUser(u)
      },
      logout: () => {
        writeSession(null)
        setToken(null)
        setUser(null)
      },
    }),
    [user],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export default AuthProvider
