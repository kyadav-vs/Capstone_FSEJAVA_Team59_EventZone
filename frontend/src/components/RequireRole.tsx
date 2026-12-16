import { useEffect } from 'react'
import { Navigate, Outlet, useLocation } from 'react-router-dom'
import { useAuth } from '../hooks/useAuth.ts'
import { useAuthDialog } from '../hooks/useAuthDialog.ts'
import { useToast } from '../hooks/useToast.ts'
import type { Role } from '../types/user.ts'

interface RequireRoleProps {
  roles: Role[]
}

/**
 * Route guard.
 * - Guest -> Home page with the Login dialog open (then back to this page after login)
 * - Logged in with the wrong role -> Home page with a message
 * - Right role -> page is shown
 *
 * Note: this only hides pages. The backend must still check the role on every protected API.
 */
function RequireRole({ roles }: RequireRoleProps) {
  const { user } = useAuth()
  const { openLogin } = useAuthDialog()
  const toast = useToast()
  const location = useLocation()
  const decision = !user ? 'guest' : roles.includes(user.role) ? 'allowed' : 'denied'
  const path = location.pathname

  useEffect(() => {
    if (decision === 'guest') openLogin({ redirectTo: path })
    else if (decision === 'denied') toast.error("You don't have access to that page")
  }, [decision, path, openLogin, toast])

  const allowed = decision === 'allowed'

  if (!allowed) {
    return <Navigate to="/" replace />
  }
  return <Outlet />
}

export default RequireRole
