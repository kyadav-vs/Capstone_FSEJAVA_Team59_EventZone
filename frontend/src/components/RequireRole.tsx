import { Navigate, Outlet, useLocation } from 'react-router-dom'
import { useAuth } from '../hooks/useAuth.ts'
import type { Role } from '../types/user.ts'

interface RequireRoleProps {
  roles: Role[]
}

/**
 * Route guard.
 * - Guest -> sent to /login (and back here after login)
 * - Logged in with the wrong role -> sent to the home page
 * - Right role -> page is shown
 *
 * Note: this only hides pages. The backend must still check the role on every protected API.
 */
function RequireRole({ roles }: RequireRoleProps) {
  const { user } = useAuth()
  const location = useLocation()

  if (!user) {
    return <Navigate to="/login" replace state={{ from: location.pathname }} />
  }
  if (!roles.includes(user.role)) {
    return <Navigate to="/" replace />
  }
  return <Outlet />
}

export default RequireRole
