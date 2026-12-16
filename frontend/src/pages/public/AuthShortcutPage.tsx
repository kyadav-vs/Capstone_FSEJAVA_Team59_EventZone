import { useEffect } from 'react'
import { Navigate } from 'react-router-dom'
import { useAuth } from '../../hooks/useAuth.ts'
import { useAuthDialog } from '../../hooks/useAuthDialog.ts'

/**
 * /login and /register are not pages any more: they open the Login / Register dialog
 * over the Home page, so old links still work.
 */
function AuthShortcutPage({ mode }: { mode: 'login' | 'register' }) {
  const { user } = useAuth()
  const { openLogin, openRegister } = useAuthDialog()

  useEffect(() => {
    if (user) return
    if (mode === 'login') openLogin()
    else openRegister()
  }, [mode, user, openLogin, openRegister])

  return <Navigate to="/" replace />
}

export default AuthShortcutPage
