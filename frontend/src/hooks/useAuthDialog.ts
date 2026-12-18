import { useContext } from 'react'
import { AuthDialogContext } from '../context/AuthDialogContext.ts'

/** const { openLogin, openRegister } = useAuthDialog() */
export function useAuthDialog() {
  const ctx = useContext(AuthDialogContext)
  if (!ctx) {
    throw new Error('useAuthDialog must be used inside <AuthDialogProvider>')
  }
  return ctx
}
