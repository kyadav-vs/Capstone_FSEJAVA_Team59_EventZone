import { useCallback, useMemo, useState, type ReactNode } from 'react'
import AuthDialog, { type AuthView } from '../components/AuthDialog.tsx'
import { AuthDialogContext, type OpenLoginOptions } from './AuthDialogContext.ts'

interface DialogState {
  open: boolean
  view: AuthView
  options: OpenLoginOptions
  /** Changes on every open so the dialog starts fresh. */
  key: number
}

/** Lets any page or button open the Login / Register dialog with useAuthDialog(). */
function AuthDialogProvider({ children }: { children: ReactNode }) {
  const [state, setState] = useState<DialogState>({ open: false, view: 'login', options: {}, key: 0 })

  const openLogin = useCallback((options: OpenLoginOptions = {}) => {
    setState((s) => ({ open: true, view: 'login', options, key: s.open ? s.key : s.key + 1 }))
  }, [])

  const openRegister = useCallback(() => {
    setState((s) => ({ open: true, view: 'register', options: {}, key: s.open ? s.key : s.key + 1 }))
  }, [])

  const close = useCallback(() => setState((s) => ({ ...s, open: false })), [])

  const value = useMemo(() => ({ openLogin, openRegister, close }), [openLogin, openRegister, close])

  return (
    <AuthDialogContext.Provider value={value}>
      {children}
      {state.open && (
        <AuthDialog key={state.key} initialView={state.view} options={state.options} onClose={close} />
      )}
    </AuthDialogContext.Provider>
  )
}

export default AuthDialogProvider
